
package com.customs.bidding_service;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.service.RedisService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("mock-auction")
class BidControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private RedisService redisService;

    @Test
    void shouldSaveBidAndRefreshRedisAfterTransactionCommit()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        String cacheKey = "auction:highest-bid:" + auctionId;

        try {
            // Place a normal bid through the actual REST API
            mockMvc.perform(post("/api/bids")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                                "auctionId": "%s",
                                "bidderId": "%s",
                                "amount": 2000.00
                            }
                            """.formatted(auctionId, bidderId)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.amount").value(2000.00));

            // Verify that PostgreSQL contains the bid
            List<Bid> savedBids =
                    bidRepository.findByAuctionId(auctionId);

            assertEquals(1, savedBids.size());

            Bid savedBid = savedBids.get(0);

            assertEquals(bidderId, savedBid.getBidderId());

            assertEquals(
                    0,
                    new BigDecimal("2000.00")
                            .compareTo(savedBid.getAmount())
            );

            assertEquals(BidStatus.VALID, savedBid.getStatus());

            // Verify that Redis was refreshed after commit
            String cachedAmount = redisService.get(cacheKey);

            assertNotNull(cachedAmount);
            assertEquals("2000.00", cachedAmount);

        } finally {
            // Delete only this test's database records
            List<Bid> testBids =
                    bidRepository.findByAuctionId(auctionId);

            bidRepository.deleteAll(testBids);

            // Delete only this test's Redis key
            redisService.delete(cacheKey);
        }
    }

    @Test
    void shouldRefreshRedisWhenDuplicateRequestIsRetried()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        String cacheKey = "auction:highest-bid:" + auctionId;

        String requestBody = """
                {
                    "auctionId": "%s",
                    "bidderId": "%s",
                    "amount": 2000.00
                }
                """.formatted(auctionId, bidderId);

        try {
            // First request: create the bid
            mockMvc.perform(post("/api/bids")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isCreated());

            // Confirm first bid is stored
            assertEquals(
                    1,
                    bidRepository.findByAuctionId(auctionId).size()
            );

            // Simulate a missing Redis cache
            redisService.delete(cacheKey);

            assertNull(redisService.get(cacheKey));

            // Second request: retry with the same idempotency key
            mockMvc.perform(post("/api/bids")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isOk());

            // No duplicate bid should be created
            assertEquals(
                    1,
                    bidRepository.findByAuctionId(auctionId).size()
            );

            // Redis should be recovered by the duplicate request
            assertEquals("2000.00", redisService.get(cacheKey));

        } finally {
            // Clean up only this test's records
            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(auctionId)
            );

            redisService.delete(cacheKey);
        }
    }
}
