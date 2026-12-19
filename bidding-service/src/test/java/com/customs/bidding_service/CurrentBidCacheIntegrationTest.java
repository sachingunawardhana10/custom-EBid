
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

        // Create a unique auction ID for this test.
        UUID testAuctionId = UUID.randomUUID();

        String cacheKey =
                "auction:highest-bid:" + testAuctionId;

        // Read existing Redis value for restoration.
        String previousValue = redisService.get(cacheKey);

        try {
            // Create the bid required by this test.
            Bid testBid = new Bid();

            testBid.setAuctionId(testAuctionId);
            testBid.setBidderId(UUID.randomUUID());
            testBid.setAmount(new BigDecimal("2000.00"));
            testBid.setStatus(BidStatus.VALID);
            testBid.setIdempotencyKey(UUID.randomUUID().toString());

            // Save the test bid to PostgreSQL.
            bidRepository.saveAndFlush(testBid);

            // Read highest VALID bid from PostgreSQL.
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

            // Refresh Redis from PostgreSQL.
            currentBidCacheService.refreshCache(testAuctionId);

            // Read updated Redis value.
            String actualAmount = redisService.get(cacheKey);

            assertEquals(
                    expectedAmount,
                    actualAmount,
                    "Redis should contain the highest valid PostgreSQL bid."
            );

        } finally {
            // Remove only the bids created for this test auction.
            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(testAuctionId)
            );

            // Restore the original Redis state.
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
            // Save both bids in PostgreSQL.
            bidRepository.saveAndFlush(earlierBid);
            bidRepository.saveAndFlush(laterBid);

            // Find the highest valid bid.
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

            // The earliest accepted bid should be selected.
            assertEquals(
                    earlierBid.getId(),
                    selectedBid.get().getId(),
                    "The earliest accepted bid should win when amounts are equal."
            );

        } finally {
            // Remove only the test bids.
            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(testAuctionId)
            );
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
