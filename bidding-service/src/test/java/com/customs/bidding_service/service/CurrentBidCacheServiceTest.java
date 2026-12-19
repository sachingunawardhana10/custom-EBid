
package com.customs.bidding_service.service;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CurrentBidCacheServiceTest {

    @Mock
    private BidRepository bidRepository;

    @Mock
    private RedisService redisService;

    @InjectMocks
    private CurrentBidCacheService currentBidCacheService;

    @Test
    void shouldSaveHighestBidToRedis() {

        UUID auctionId = UUID.randomUUID();

        Bid highestBid = new Bid();
        highestBid.setAuctionId(auctionId);
        highestBid.setAmount(new BigDecimal("25000.00"));
        highestBid.setStatus(BidStatus.VALID);

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID))
                .thenReturn(Optional.of(highestBid));

        currentBidCacheService.refreshCache(auctionId);

        verify(redisService).save(
                "auction:highest-bid:" + auctionId,
                "25000.00"
        );
    }

    @Test
    void shouldDeleteCacheWhenNoValidBidExists() {

        UUID auctionId = UUID.randomUUID();

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID))
                .thenReturn(Optional.empty());

        currentBidCacheService.refreshCache(auctionId);

        verify(redisService).delete(
                "auction:highest-bid:" + auctionId
        );
    }

    @Test
    void shouldNotFailWhenRedisIsUnavailable() {

        UUID auctionId = UUID.randomUUID();

        Bid highestBid = new Bid();
        highestBid.setAuctionId(auctionId);
        highestBid.setAmount(new BigDecimal("30000.00"));
        highestBid.setStatus(BidStatus.VALID);

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId,
                        BidStatus.VALID))
                .thenReturn(Optional.of(highestBid));

        doThrow(new RuntimeException("Redis unavailable"))
                .when(redisService)
                .save(
                        "auction:highest-bid:" + auctionId,
                        "30000.00"
                );

        currentBidCacheService.refreshCache(auctionId);

        verify(redisService).save(
                "auction:highest-bid:" + auctionId,
                "30000.00"
        );
    }
}
