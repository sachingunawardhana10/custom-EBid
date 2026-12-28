
package com.customs.bidding_service;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.service.CurrentBidCacheService;
import com.customs.bidding_service.service.RedisService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@ActiveProfiles("mock-auction")
class CurrentBidCacheIntegrationTest {

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private CurrentBidCacheService currentBidCacheService;

    @Autowired
    private RedisService redisService;

    @Test
    void shouldRefreshRedisUsingHighestValidPostgresBid() {

        UUID testAuctionId = UUID.randomUUID();

        String cacheKey =
                "auction:highest-bid:" + testAuctionId;

        String previousValue = redisService.get(cacheKey);

        try {
            Bid testBid = new Bid();

            testBid.setAuctionId(testAuctionId);
            testBid.setBidderId(UUID.randomUUID());
            testBid.setAmount(new BigDecimal("2000.00"));
            testBid.setStatus(BidStatus.VALID);
            testBid.setIdempotencyKey(UUID.randomUUID().toString());

            bidRepository.saveAndFlush(testBid);

            Optional<Bid> highestBid =
                    bidRepository
                            .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                                    testAuctionId,
                                    BidStatus.VALID
                            );

            assertNotNull(
                    highestBid.orElse(null),
                    "The test bid should exist in PostgreSQL."
            );

            String expectedAmount =
                    highestBid.get().getAmount().toPlainString();

            currentBidCacheService.refreshCache(testAuctionId);

            String actualAmount = redisService.get(cacheKey);

            assertEquals(
                    expectedAmount,
                    actualAmount,
                    "Redis should contain the highest valid PostgreSQL bid."
            );

        } finally {

            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(testAuctionId)
            );

            if (previousValue == null) {
                redisService.delete(cacheKey);
            } else {
                redisService.save(cacheKey, previousValue);
            }
        }
    }

    @Test
    void shouldSelectEarliestAcceptedBidWhenAmountsAreEqual()
            throws Exception {

        UUID testAuctionId = UUID.randomUUID();

        LocalDateTime earlierTime =
                LocalDateTime.now().minusMinutes(10);

        LocalDateTime laterTime =
                LocalDateTime.now().minusMinutes(5);

        Bid earlierBid = new Bid();

        earlierBid.setAuctionId(testAuctionId);
        earlierBid.setBidderId(UUID.randomUUID());
        earlierBid.setAmount(new BigDecimal("30000"));
        earlierBid.setStatus(BidStatus.VALID);

        setCreatedAt(earlierBid, earlierTime);

        Bid laterBid = new Bid();

        laterBid.setAuctionId(testAuctionId);
        laterBid.setBidderId(UUID.randomUUID());
        laterBid.setAmount(new BigDecimal("30000"));
        laterBid.setStatus(BidStatus.VALID);

        setCreatedAt(laterBid, laterTime);

        try {
            bidRepository.saveAndFlush(earlierBid);
            bidRepository.saveAndFlush(laterBid);

            Optional<Bid> selectedBid =
                    bidRepository
                            .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                                    testAuctionId,
                                    BidStatus.VALID
                            );

            assertNotNull(
                    selectedBid.orElse(null),
                    "A valid bid should be returned."
            );

            assertEquals(
                    earlierBid.getId(),
                    selectedBid.get().getId(),
                    "The earliest accepted bid should win when amounts are equal."
            );

        } finally {

            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(testAuctionId)
            );
        }
    }

    @Test
    void shouldRecoverRedisCacheFromPostgres() {

        UUID testAuctionId = UUID.randomUUID();

        String cacheKey =
                "auction:highest-bid:" + testAuctionId;

        String previousValue = redisService.get(cacheKey);

        try {
            // Save a valid bid in PostgreSQL.
            Bid testBid = new Bid();

            testBid.setAuctionId(testAuctionId);
            testBid.setBidderId(UUID.randomUUID());
            testBid.setAmount(new BigDecimal("45000.00"));
            testBid.setStatus(BidStatus.VALID);
            testBid.setIdempotencyKey(UUID.randomUUID().toString());

            bidRepository.saveAndFlush(testBid);

            // Simulate a lost Redis cache entry.
            redisService.delete(cacheKey);

            assertNull(
                    redisService.get(cacheKey),
                    "Redis cache should initially be empty."
            );

            // Rebuild caches using PostgreSQL data.
            currentBidCacheService.recoverAllCaches();

            // Verify that the cache has been restored.
            assertEquals(
                    "45000.00",
                    redisService.get(cacheKey),
                    "Redis should recover the highest bid from PostgreSQL."
            );

        } finally {

            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(testAuctionId)
            );

            if (previousValue == null) {
                redisService.delete(cacheKey);
            } else {
                redisService.save(cacheKey, previousValue);
            }
        }
    }

    private void setCreatedAt(
            Bid bid,
            LocalDateTime createdAt
    ) throws Exception {

        Field createdAtField =
                Bid.class.getDeclaredField("createdAt");

        createdAtField.setAccessible(true);

        createdAtField.set(bid, createdAt);
    }
}
