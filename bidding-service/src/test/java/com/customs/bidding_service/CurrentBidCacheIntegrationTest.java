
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

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("mock-auction")
class CurrentBidCacheIntegrationTest {

    private static final UUID AUCTION_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    private static final String CACHE_KEY =
            "auction:highest-bid:" + AUCTION_ID;

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private CurrentBidCacheService currentBidCacheService;

    @Autowired
    private RedisService redisService;

    @Test
    void shouldRefreshRedisUsingHighestValidPostgresBid() {

        // Read existing Redis value for restoration
        String previousValue = redisService.get(CACHE_KEY);

        try {
            // Read highest VALID bid from PostgreSQL
            Optional<Bid> highestBid =
                    bidRepository
                            .findTopByAuctionIdAndStatusOrderByAmountDesc(
                                    AUCTION_ID,
                                    BidStatus.VALID
                            );

            assertNotNull(highestBid.orElse(null),
                    "An existing valid bid is required for this test.");

            String expectedAmount =
                    highestBid.get().getAmount().toPlainString();

            // Refresh Redis from PostgreSQL
            currentBidCacheService.refreshCache(AUCTION_ID);

            // Read updated Redis value
            String actualAmount = redisService.get(CACHE_KEY);

            assertEquals(expectedAmount, actualAmount);

            System.out.println("PostgreSQL highest bid: " + expectedAmount);
            System.out.println("Redis cached value: " + actualAmount);

        } finally {
            // Restore the original Redis state
            if (previousValue == null) {
                redisService.delete(CACHE_KEY);
            } else {
                redisService.save(CACHE_KEY, previousValue);
            }
        }
    }
}
