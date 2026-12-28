package com.customs.bidding_service.service;

import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.repository.AutoBidRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoBidRecoveryServiceTest {

    @Mock
    private AutoBidRepository autoBidRepository;

    @Mock
    private AutoBiddingEngineService autoBiddingEngineService;

    @Mock
    private CurrentBidCacheService currentBidCacheService;

    @InjectMocks
    private AutoBidRecoveryService autoBidRecoveryService;

    private UUID auctionId;

    @BeforeEach
    void setUp() {
        auctionId = UUID.randomUUID();
    }

    @Test
    void shouldRecoverActiveAuctionsAndRefreshCache() {

        when(autoBidRepository.findDistinctAuctionIdsByStatus(
                AutoBidStatus.ACTIVE))
                .thenReturn(List.of(auctionId));

        autoBidRecoveryService.recoverPendingAutomaticBids();

        verify(autoBiddingEngineService)
                .processAutomaticBids(auctionId);

        verify(currentBidCacheService)
                .refreshCache(auctionId);
    }

    @Test
    void shouldDoNothingWhenNoActiveAuctionsExist() {

        when(autoBidRepository.findDistinctAuctionIdsByStatus(
                AutoBidStatus.ACTIVE))
                .thenReturn(List.of());

        autoBidRecoveryService.recoverPendingAutomaticBids();

        verify(autoBiddingEngineService, never())
                .processAutomaticBids(any());

        verify(currentBidCacheService, never())
                .refreshCache(any());
    }

    @Test
    void shouldContinueRecoveryWhenOneAuctionFails() {

        UUID secondAuctionId = UUID.randomUUID();

        when(autoBidRepository.findDistinctAuctionIdsByStatus(
                AutoBidStatus.ACTIVE))
                .thenReturn(List.of(auctionId, secondAuctionId));

        doThrow(new RuntimeException("Recovery failed"))
                .when(autoBiddingEngineService)
                .processAutomaticBids(auctionId);

        autoBidRecoveryService.recoverPendingAutomaticBids();

        verify(autoBiddingEngineService)
                .processAutomaticBids(auctionId);

        verify(autoBiddingEngineService)
                .processAutomaticBids(secondAuctionId);

        verify(currentBidCacheService, never())
                .refreshCache(auctionId);

        verify(currentBidCacheService)
                .refreshCache(secondAuctionId);
    }

    @Test
    void shouldHandleRepositoryFailure() {

        when(autoBidRepository.findDistinctAuctionIdsByStatus(
                AutoBidStatus.ACTIVE))
                .thenThrow(new RuntimeException("Database unavailable"));

        autoBidRecoveryService.recoverPendingAutomaticBids();

        verifyNoInteractions(autoBiddingEngineService);
        verifyNoInteractions(currentBidCacheService);
    }

    @Test
    void shouldHandleCacheRefreshFailureAndContinueRecovery() {

        UUID secondAuctionId = UUID.randomUUID();

        when(autoBidRepository.findDistinctAuctionIdsByStatus(
                AutoBidStatus.ACTIVE))
                .thenReturn(List.of(auctionId, secondAuctionId));

        doThrow(new RuntimeException("Redis unavailable"))
                .when(currentBidCacheService)
                .refreshCache(auctionId);

        autoBidRecoveryService.recoverPendingAutomaticBids();

        verify(autoBiddingEngineService)
                .processAutomaticBids(auctionId);

        verify(autoBiddingEngineService)
                .processAutomaticBids(secondAuctionId);

        verify(currentBidCacheService)
                .refreshCache(auctionId);

        verify(currentBidCacheService)
                .refreshCache(secondAuctionId);
    }
}
