
package com.customs.bidding_service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.service.RedisService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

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

    @MockitoBean
    private AuctionServiceClient auctionServiceClient;

    @BeforeEach
    void setUpAuctionServiceMock() {

        Instant now = Instant.now();

        AuctionServiceClient.AuctionDetails activeAuction =
                new AuctionServiceClient.AuctionDetails(
                        UUID.randomUUID(),
                        "ACTIVE",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        now.minusSeconds(3600),
                        now.plusSeconds(3600)
                );

        when(auctionServiceClient.getAuctionDetails(any(UUID.class)))
                .thenReturn(activeAuction);
    }

    @Test
    void shouldSaveBidAndRefreshRedisAfterTransactionCommit()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        String cacheKey = "auction:highest-bid:" + auctionId;

        try {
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

            String cachedAmount = redisService.get(cacheKey);

            assertNotNull(cachedAmount);
            assertEquals("2000.00", cachedAmount);

        } finally {
            List<Bid> testBids =
                    bidRepository.findByAuctionId(auctionId);

            bidRepository.deleteAll(testBids);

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
            mockMvc.perform(post("/api/bids")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isCreated());

            assertEquals(
                    1,
                    bidRepository.findByAuctionId(auctionId).size()
            );

            redisService.delete(cacheKey);

            assertNull(redisService.get(cacheKey));

            mockMvc.perform(post("/api/bids")
                    .header("Idempotency-Key", idempotencyKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isOk());

            assertEquals(
                    1,
                    bidRepository.findByAuctionId(auctionId).size()
            );

            assertEquals("2000.00", redisService.get(cacheKey));

        } finally {
            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(auctionId)
            );

            redisService.delete(cacheKey);
        }
    }

    @Test
    void shouldRejectBidWhenAuctionIsNotActive()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        Instant now = Instant.now();

        AuctionServiceClient.AuctionDetails cancelledAuction =
                new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "CANCELLED",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        now.minusSeconds(3600),
                        now.plusSeconds(3600)
                );

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(cancelledAuction);

        try {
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
                    .andExpect(status().isBadRequest());

            assertEquals(
                    0,
                    bidRepository.findByAuctionId(auctionId).size(),
                    "A bid must not be saved for a cancelled auction."
            );

        } finally {
            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(auctionId)
            );

            redisService.delete(
                    "auction:highest-bid:" + auctionId
            );
        }
    }
}
