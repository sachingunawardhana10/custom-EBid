
package com.customs.bidding_service.service;

import com.customs.bidding_service.dto.AutoBidRequest;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.repository.AutoBidRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.transaction.PlatformTransactionManager;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoBidServiceTest {

    @Mock
    private AutoBidRepository autoBidRepository;

    @Mock
    private AutoBiddingEngineService autoBiddingEngineService;

    @Mock
    private CurrentBidCacheService currentBidCacheService;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private EntityManager entityManager;

    private AutoBidService autoBidService;

    private UUID auctionId;
    private UUID bidderId;

    @BeforeEach
    void setUp() {

        auctionId = UUID.randomUUID();
        bidderId = UUID.randomUUID();

        autoBidService = new AutoBidService(
                autoBidRepository,
                autoBiddingEngineService,
                currentBidCacheService,
                transactionManager,
                entityManager
        );
    }

    @Test
    void shouldCreateNewAutoBid() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                new BigDecimal("30000")
        );

        when(autoBidRepository.findByAuctionIdAndBidderId(
                auctionId, bidderId
        )).thenReturn(Optional.empty());

        when(autoBidRepository.save(any(AutoBid.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AutoBid result = autoBidService.createOrUpdateAutoBid(
                request, bidderId
        );

        assertEquals(auctionId, result.getAuctionId());
        assertEquals(bidderId, result.getBidderId());

        assertEquals(
                0,
                result.getMaximumAmount().compareTo(
                        new BigDecimal("30000")
                )
        );

        assertEquals(AutoBidStatus.ACTIVE, result.getStatus());

        verify(autoBidRepository).save(any(AutoBid.class));
    }

    @Test
    void shouldUpdateExistingAutoBid() {

        AutoBid existing = new AutoBid();
        existing.setAuctionId(auctionId);
        existing.setBidderId(bidderId);
        existing.setMaximumAmount(new BigDecimal("20000"));

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                new BigDecimal("35000")
        );

        when(autoBidRepository.findByAuctionIdAndBidderId(
                auctionId, bidderId
        )).thenReturn(Optional.of(existing));

        when(autoBidRepository.save(any(AutoBid.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AutoBid result = autoBidService.createOrUpdateAutoBid(
                request, bidderId
        );

        assertSame(existing, result);

        assertEquals(
                0,
                result.getMaximumAmount().compareTo(
                        new BigDecimal("35000")
                )
        );

        verify(autoBidRepository).save(existing);
    }

    @Test
    void shouldRejectNullRequest() {

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        null, bidderId
                )
        );

        verifyNoInteractions(autoBidRepository);
    }

    @Test
    void shouldRejectNullAuctionId() {

        AutoBidRequest request = new AutoBidRequest(
                null,
                bidderId,
                new BigDecimal("30000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request, bidderId
                )
        );
    }

    @Test
    void shouldRejectNullBidderId() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                null,
                new BigDecimal("30000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request, bidderId
                )
        );
    }

    @Test
    void shouldRejectNullMaximumAmount() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request, bidderId
                )
        );
    }

    @Test
    void shouldRejectZeroMaximumAmount() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                BigDecimal.ZERO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request, bidderId
                )
        );
    }

    @Test
    void shouldRejectNegativeMaximumAmount() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                new BigDecimal("-1000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request, bidderId
                )
        );
    }

    @Test
    void shouldCancelExistingAutoBid() {

        UUID autoBidId = UUID.randomUUID();

        AutoBid existing = new AutoBid();
        existing.setAuctionId(auctionId);
        existing.setBidderId(bidderId);
        existing.setMaximumAmount(new BigDecimal("30000"));
        existing.setStatus(AutoBidStatus.ACTIVE);

        Query mockQuery = mock(Query.class);

        when(entityManager.createNativeQuery(anyString()))
                .thenReturn(mockQuery);

        when(mockQuery.setParameter(anyInt(), any()))
                .thenReturn(mockQuery);

        when(autoBidRepository.findByIdAndBidderId(
                autoBidId, bidderId
        )).thenReturn(Optional.of(existing));

        autoBidService.cancelAutoBid(autoBidId, bidderId);

        assertEquals(
                AutoBidStatus.CANCELLED,
                existing.getStatus()
        );

        verify(autoBidRepository).save(existing);
        verifyNoInteractions(autoBiddingEngineService);
    }

    @Test
    void shouldRejectNullAutoBidIdWhenCancelling() {

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.cancelAutoBid(
                        null, bidderId
                )
        );

        verifyNoInteractions(autoBidRepository);
    }

    @Test
    void shouldRejectCancellationWhenAutoBidDoesNotExist() {

        UUID autoBidId = UUID.randomUUID();

        when(autoBidRepository.findByIdAndBidderId(
                autoBidId, bidderId
        )).thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.cancelAutoBid(
                        autoBidId, bidderId
                )
        );

        verify(autoBidRepository, never()).save(any(AutoBid.class));
    }

    @Test
    void shouldTriggerAutomaticBiddingWhenNoTransactionIsActive() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                new BigDecimal("35000")
        );

        when(autoBidRepository.findByAuctionIdAndBidderId(
                auctionId, bidderId
        )).thenReturn(Optional.empty());

        when(autoBidRepository.save(any(AutoBid.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        autoBidService.createOrUpdateAutoBid(
                request, bidderId
        );

        verify(autoBiddingEngineService)
                .processAutomaticBids(auctionId);
    }

    @Test
    void shouldNotTriggerEngineWhenValidationFails() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                BigDecimal.ZERO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request, bidderId
                )
        );

        verifyNoInteractions(autoBiddingEngineService);
        verifyNoInteractions(autoBidRepository);
    }
        @Test
    void shouldRejectAutoBidCreationForAnotherBidder() {

        UUID authenticatedBidderId = UUID.randomUUID();
        UUID differentBidderId = UUID.randomUUID();

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                differentBidderId,
                new BigDecimal("30000")
        );

        assertThrows(
                SecurityException.class,
                () -> autoBidService.createOrUpdateAutoBid(
                        request,
                        authenticatedBidderId
                )
        );

        verifyNoInteractions(autoBidRepository);
        verifyNoInteractions(autoBiddingEngineService);
        verifyNoInteractions(currentBidCacheService);
    }
        @Test
    void shouldRejectCancellationOfAnotherBiddersAutoBid() {

        UUID autoBidId = UUID.randomUUID();
        UUID authenticatedBidderId = UUID.randomUUID();

        when(autoBidRepository.findByIdAndBidderId(
                autoBidId,
                authenticatedBidderId
        )).thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.cancelAutoBid(
                        autoBidId,
                        authenticatedBidderId
                )
        );

        verify(autoBidRepository).findByIdAndBidderId(
                autoBidId,
                authenticatedBidderId
        );

        verify(autoBidRepository, never()).save(any(AutoBid.class));
    }
}
