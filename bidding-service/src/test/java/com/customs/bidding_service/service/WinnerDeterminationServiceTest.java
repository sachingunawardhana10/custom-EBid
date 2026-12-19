
package com.customs.bidding_service.service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.AuctionResultRepository;
import com.customs.bidding_service.repository.BidRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WinnerDeterminationServiceTest {

    @Mock
    private AuctionResultRepository auctionResultRepository;

    @Mock
    private BidRepository bidRepository;

    @Mock
    private AuctionServiceClient auctionServiceClient;

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query query;

    @InjectMocks
    private WinnerDeterminationService winnerDeterminationService;

    private UUID auctionId;
    private UUID bidderId;

    @BeforeEach
    void setUp() {

        auctionId = UUID.randomUUID();
        bidderId = UUID.randomUUID();

        // Lenient stubbing prevents unnecessary stubbing errors
        // in tests that return before executing the advisory lock.
        lenient().when(entityManager.createNativeQuery(anyString()))
                .thenReturn(query);

        lenient().when(query.setParameter(eq(1), eq(auctionId.toString())))
                .thenReturn(query);

        lenient().when(query.getResultList())
                .thenReturn(Collections.emptyList());
    }

    @Test
    void shouldRejectWinnerDeterminationWhenAuctionIdIsNull() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> winnerDeterminationService.determineWinner(null)
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(
                auctionResultRepository,
                bidRepository,
                auctionServiceClient
        );
    }

    @Test
    void shouldDetermineWinnerUsingHighestValidBid() throws Exception {

        Bid winningBid = new Bid();

        UUID winningBidId = UUID.randomUUID();

        setBidId(winningBid, winningBidId);

        winningBid.setAuctionId(auctionId);
        winningBid.setBidderId(bidderId);
        winningBid.setAmount(new BigDecimal("30000"));
        winningBid.setStatus(BidStatus.VALID);

        when(auctionResultRepository.findByAuctionId(auctionId))
                .thenReturn(Optional.empty());

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ENDED",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        null,
                        null
                ));

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID
                ))
                .thenReturn(Optional.of(winningBid));

        when(auctionResultRepository.save(any(AuctionResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuctionResult result =
                winnerDeterminationService.determineWinner(auctionId);

        assertEquals(auctionId, result.getAuctionId());
        assertEquals(bidderId, result.getWinnerId());
        assertEquals(winningBidId, result.getWinningBidId());

        assertEquals(
                0,
                result.getWinningAmount()
                        .compareTo(new BigDecimal("30000"))
        );

        verify(auctionResultRepository).save(any(AuctionResult.class));
    }

    @Test
    void shouldRejectWinnerDeterminationWhenAuctionIsActive() {

        when(auctionResultRepository.findByAuctionId(auctionId))
                .thenReturn(Optional.empty());

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ACTIVE",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        null,
                        null
                ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> winnerDeterminationService.determineWinner(auctionId)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        verify(bidRepository, never())
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        any(UUID.class),
                        any(BidStatus.class)
                );

        verify(auctionResultRepository, never())
                .save(any(AuctionResult.class));
    }

    @Test
    void shouldRejectWinnerDeterminationWhenNoValidBidsExist() {

        when(auctionResultRepository.findByAuctionId(auctionId))
                .thenReturn(Optional.empty());

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ENDED",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        null,
                        null
                ));

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID
                ))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> winnerDeterminationService.determineWinner(auctionId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(auctionResultRepository, never())
                .save(any(AuctionResult.class));
    }

    @Test
    void shouldReturnExistingResultWithoutCreatingDuplicate() {

        AuctionResult existingResult = new AuctionResult();

        existingResult.setAuctionId(auctionId);
        existingResult.setWinnerId(bidderId);
        existingResult.setWinningBidId(UUID.randomUUID());
        existingResult.setWinningAmount(new BigDecimal("30000"));

        when(auctionResultRepository.findByAuctionId(auctionId))
                .thenReturn(Optional.of(existingResult));

        AuctionResult result =
                winnerDeterminationService.determineWinner(auctionId);

        assertSame(existingResult, result);

        verify(auctionResultRepository, never())
                .save(any(AuctionResult.class));

        verifyNoInteractions(auctionServiceClient, bidRepository);
    }

    @Test
    void shouldReturnNotFoundWhenAuctionDoesNotExist() {

        when(auctionResultRepository.findByAuctionId(auctionId))
                .thenReturn(Optional.empty());

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenThrow(HttpClientErrorException.NotFound.create(
                        HttpStatus.NOT_FOUND,
                        "Not Found",
                        HttpHeaders.EMPTY,
                        null,
                        null
                ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> winnerDeterminationService.determineWinner(auctionId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());

        verify(bidRepository, never())
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        any(UUID.class),
                        any(BidStatus.class)
                );

        verify(auctionResultRepository, never())
                .save(any(AuctionResult.class));
    }

    @Test
    void shouldReturnServiceUnavailableWhenAuctionServiceConnectionFails() {

        when(auctionResultRepository.findByAuctionId(auctionId))
                .thenReturn(Optional.empty());

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenThrow(new ResourceAccessException(
                        "Auction Service connection failed."
                ));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> winnerDeterminationService.determineWinner(auctionId)
        );

        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                exception.getStatusCode()
        );

        verify(bidRepository, never())
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        any(UUID.class),
                        any(BidStatus.class)
                );

        verify(auctionResultRepository, never())
                .save(any(AuctionResult.class));
    }

    private void setBidId(Bid bid, UUID id) throws Exception {

        Field idField = Bid.class.getDeclaredField("id");

        idField.setAccessible(true);

        idField.set(bid, id);
    }
}
