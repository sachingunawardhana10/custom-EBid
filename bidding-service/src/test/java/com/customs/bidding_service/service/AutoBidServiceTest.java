
package com.customs.bidding_service.service;

import com.customs.bidding_service.dto.AutoBidRequest;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.repository.AutoBidRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoBidServiceTest {

    @Mock
    private AutoBidRepository autoBidRepository;

    @InjectMocks
    private AutoBidService autoBidService;

    private UUID auctionId;
    private UUID bidderId;

    @BeforeEach
    void setUp() {
        auctionId = UUID.randomUUID();
        bidderId = UUID.randomUUID();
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

        AutoBid result = autoBidService.createOrUpdateAutoBid(request);

        assertEquals(auctionId, result.getAuctionId());
        assertEquals(bidderId, result.getBidderId());
        assertEquals(0, result.getMaximumAmount()
                .compareTo(new BigDecimal("30000")));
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

        AutoBid result = autoBidService.createOrUpdateAutoBid(request);

        assertSame(existing, result);
        assertEquals(0, result.getMaximumAmount()
                .compareTo(new BigDecimal("35000")));

        verify(autoBidRepository).save(existing);
    }

    @Test
    void shouldRejectNullRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(null)
        );

        verifyNoInteractions(autoBidRepository);
    }

    @Test
    void shouldRejectNullAuctionId() {
        AutoBidRequest request = new AutoBidRequest(
                null, bidderId, new BigDecimal("30000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(request)
        );
    }

    @Test
    void shouldRejectNullBidderId() {
        AutoBidRequest request = new AutoBidRequest(
                auctionId, null, new BigDecimal("30000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(request)
        );
    }

    @Test
    void shouldRejectNullMaximumAmount() {
        AutoBidRequest request = new AutoBidRequest(
                auctionId, bidderId, null
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(request)
        );
    }

    @Test
    void shouldRejectZeroMaximumAmount() {
        AutoBidRequest request = new AutoBidRequest(
                auctionId, bidderId, BigDecimal.ZERO
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(request)
        );
    }

    @Test
    void shouldRejectNegativeMaximumAmount() {
        AutoBidRequest request = new AutoBidRequest(
                auctionId, bidderId, new BigDecimal("-1000")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.createOrUpdateAutoBid(request)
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

        when(autoBidRepository.findById(autoBidId))
                .thenReturn(Optional.of(existing));

        autoBidService.cancelAutoBid(autoBidId);

        assertEquals(AutoBidStatus.CANCELLED, existing.getStatus());

        verify(autoBidRepository).save(existing);
    }

    @Test
    void shouldRejectNullAutoBidIdWhenCancelling() {
        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.cancelAutoBid(null)
        );

        verifyNoInteractions(autoBidRepository);
    }

    @Test
    void shouldRejectCancellationWhenAutoBidDoesNotExist() {
        UUID autoBidId = UUID.randomUUID();

        when(autoBidRepository.findById(autoBidId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.cancelAutoBid(autoBidId)
        );

        verify(autoBidRepository, never()).save(any(AutoBid.class));
    }
}
