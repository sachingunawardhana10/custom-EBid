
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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

    @Mock
    private Query nativeQuery;

    private AutoBidService autoBidService;

    private UUID auctionId;
    private UUID bidderId;

    @BeforeEach
    void setUp() {

        auctionId = UUID.randomUUID();
        bidderId = UUID.randomUUID();

        lenient().when(entityManager.createNativeQuery(anyString()))
                .thenReturn(nativeQuery);

        lenient().when(nativeQuery.setParameter(
                eq(1), eq(auctionId.toString())))
                .thenReturn(nativeQuery);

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

        AutoBid result = autoBidService.createOrUpdateAutoBid(request);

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

        AutoBid result = autoBidService.createOrUpdateAutoBid(request);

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
                () -> autoBidService.createOrUpdateAutoBid(null)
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
                () -> autoBidService.createOrUpdateAutoBid(request)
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
                () -> autoBidService.createOrUpdateAutoBid(request)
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
                () -> autoBidService.createOrUpdateAutoBid(request)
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
                () -> autoBidService.createOrUpdateAutoBid(request)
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
                () -> autoBidService.createOrUpdateAutoBid(request)
        );
    }

    @Test
    void shouldCancelExistingAutoBidUsingAuctionLock() {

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

        verify(entityManager).createNativeQuery(
                "SELECT pg_advisory_xact_lock(hashtext(?1))");

        verify(nativeQuery).setParameter(1, auctionId.toString());
        verify(entityManager).refresh(existing);
        verify(autoBidRepository).save(existing);

        verifyNoInteractions(autoBiddingEngineService);
        verifyNoInteractions(currentBidCacheService);
    }

    @Test
    void shouldNotChangeExhaustedAutoBidWhenCancelling() {

        UUID autoBidId = UUID.randomUUID();

        AutoBid existing = new AutoBid();
        existing.setAuctionId(auctionId);
        existing.setBidderId(bidderId);
        existing.setMaximumAmount(new BigDecimal("30000"));
        existing.setStatus(AutoBidStatus.EXHAUSTED);

        when(autoBidRepository.findById(autoBidId))
                .thenReturn(Optional.of(existing));

        autoBidService.cancelAutoBid(autoBidId);

        assertEquals(AutoBidStatus.EXHAUSTED, existing.getStatus());

        verify(entityManager).refresh(existing);
        verify(autoBidRepository, never()).save(any(AutoBid.class));
    }

    @Test
    void shouldNotChangeAlreadyCancelledAutoBidWhenCancelling() {

        UUID autoBidId = UUID.randomUUID();

        AutoBid existing = new AutoBid();
        existing.setAuctionId(auctionId);
        existing.setBidderId(bidderId);
        existing.setMaximumAmount(new BigDecimal("30000"));
        existing.setStatus(AutoBidStatus.CANCELLED);

        when(autoBidRepository.findById(autoBidId))
                .thenReturn(Optional.of(existing));

        autoBidService.cancelAutoBid(autoBidId);

        assertEquals(AutoBidStatus.CANCELLED, existing.getStatus());

        verify(entityManager).refresh(existing);
        verify(autoBidRepository, never()).save(any(AutoBid.class));
    }

    @Test
    void shouldRejectNullAutoBidIdWhenCancelling() {

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBidService.cancelAutoBid(null)
        );

        verifyNoInteractions(autoBidRepository);
        verifyNoInteractions(entityManager);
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
        verifyNoInteractions(entityManager);
    }

    @Test
    void shouldTriggerAutomaticBiddingAndRefreshCacheWhenNoTransactionIsActive() {

        AutoBidRequest request = new AutoBidRequest(
                auctionId,
                bidderId,
                new BigDecimal("35000")
        );

        when(autoBidRepository.findByAuctionIdAndBidderId(
                auctionId,
                bidderId
        )).thenReturn(Optional.empty());

        when(autoBidRepository.save(any(AutoBid.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        autoBidService.createOrUpdateAutoBid(request);

        verify(autoBiddingEngineService).processAutomaticBids(auctionId);
        verify(currentBidCacheService).refreshCache(auctionId);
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
                () -> autoBidService.createOrUpdateAutoBid(request)
        );

        verifyNoInteractions(autoBiddingEngineService);
        verifyNoInteractions(currentBidCacheService);
        verifyNoInteractions(autoBidRepository);
    }
}
