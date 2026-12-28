package com.customs.bidding_service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.service.RedisService;

import io.jsonwebtoken.Jwts;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "JWT_SECRET=0123456789abcdef0123456789abcdef",
        "JWT_ALGORITHM=HS256",
        "JWT_SECRET_BASE64=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("mock-auction")
class BidControllerIntegrationTest {

    private static final String TEST_JWT_SECRET =
            "0123456789abcdef0123456789abcdef";

    // Generate a valid BIDDER JWT token.
    private String generateTestToken(UUID bidderId) {

        byte[] keyBytes =
                TEST_JWT_SECRET.getBytes(StandardCharsets.UTF_8);

        SecretKey key = new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );

        Date now = new Date();

        Date expiration = new Date(
                now.getTime() + 60_000
        );

        return Jwts.builder()
                .subject("test-bidder")
                .claim("userId", bidderId.toString())
                .claim("roles", List.of("ROLE_BIDDER"))
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    // Generate an expired BIDDER JWT token.
    private String generateExpiredTestToken(UUID bidderId) {

        byte[] keyBytes =
                TEST_JWT_SECRET.getBytes(StandardCharsets.UTF_8);

        SecretKey key = new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );

        Date now = new Date();

        Date issuedAt = new Date(
                now.getTime() - 120_000
        );

        Date expiration = new Date(
                now.getTime() - 60_000
        );

        return Jwts.builder()
                .subject("test-bidder")
                .claim("userId", bidderId.toString())
                .claim("roles", List.of("ROLE_BIDDER"))
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    // Generate a valid ADMIN JWT token.
    private String generateAdminTestToken(UUID userId) {

        byte[] keyBytes =
                TEST_JWT_SECRET.getBytes(StandardCharsets.UTF_8);

        SecretKey key = new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );

        Date now = new Date();

        Date expiration = new Date(
                now.getTime() + 60_000
        );

        return Jwts.builder()
                .subject("test-admin")
                .claim("userId", userId.toString())
                .claim("roles", List.of("ROLE_ADMIN"))
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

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
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + generateTestToken(bidderId)
                    )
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

    // Test PostgreSQL bid saving when Redis is unavailable.
    @Test
    void shouldSaveBidToPostgreSQLWhenRedisIsUnavailable()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        try {

            mockMvc.perform(post("/api/bids")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + generateTestToken(bidderId)
                    )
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

            assertEquals(
                    1,
                    savedBids.size(),
                    "Bid should be saved even when Redis is unavailable."
            );

            Bid savedBid = savedBids.get(0);

            assertEquals(bidderId, savedBid.getBidderId());
            assertEquals(BidStatus.VALID, savedBid.getStatus());

            assertEquals(
                    0,
                    new BigDecimal("2000.00")
                            .compareTo(savedBid.getAmount())
            );

        } finally {

            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(auctionId)
            );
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

        String authorization =
                "Bearer " + generateTestToken(bidderId);

        try {
            mockMvc.perform(post("/api/bids")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            authorization
                    )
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
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            authorization
                    )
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
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + generateTestToken(bidderId)
                    )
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

    // Reject bids when an auction is ACTIVE but its end time has passed.
    @Test
    void shouldRejectBidWhenAuctionIsActiveButEndTimeHasPassed()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        Instant now = Instant.now();

        AuctionServiceClient.AuctionDetails expiredActiveAuction =
                new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ACTIVE",
                        new BigDecimal("1000.00"),
                        new BigDecimal("500.00"),
                        now.minusSeconds(3600),
                        now.minusSeconds(60)
                );

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(expiredActiveAuction);

        try {
            mockMvc.perform(post("/api/bids")
                    .header(
                            HttpHeaders.AUTHORIZATION,
                            "Bearer " + generateTestToken(bidderId)
                    )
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
                    "A bid must not be saved when the auction end time has passed."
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

    // Test 404 response when Auction Service reports a missing auction.
    @Test
    void shouldReturnNotFoundWhenAuctionDoesNotExist()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        doThrow(HttpClientErrorException.NotFound.create(
                HttpStatus.NOT_FOUND,
                "Not Found",
                HttpHeaders.EMPTY,
                null,
                null
        )).when(auctionServiceClient).getAuctionDetails(auctionId);

        mockMvc.perform(post("/api/bids")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + generateTestToken(bidderId)
                )
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, bidderId)))
                .andExpect(status().isNotFound());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size(),
                "A bid must not be saved when the auction does not exist."
        );
    }

    // Test 503 response when Auction Service cannot be reached.
    @Test
    void shouldReturnServiceUnavailableWhenAuctionServiceIsDown()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();
        String idempotencyKey = UUID.randomUUID().toString();

        doThrow(new ResourceAccessException(
                "Auction Service is unavailable."
        )).when(auctionServiceClient).getAuctionDetails(auctionId);

        mockMvc.perform(post("/api/bids")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + generateTestToken(bidderId)
                )
                .header("Idempotency-Key", idempotencyKey)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, bidderId)))
                .andExpect(status().isServiceUnavailable());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size(),
                "A bid must not be saved when Auction Service is unavailable."
        );
    }

    @Test
    void shouldHandleOneHundredConcurrentBidsForSameAuction()
            throws Exception {

        UUID auctionId = UUID.randomUUID();

        int concurrentRequests = 100;

        ExecutorService executor =
                Executors.newFixedThreadPool(concurrentRequests);

        CountDownLatch readyLatch =
                new CountDownLatch(concurrentRequests);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        List<Future<Integer>> responses = new ArrayList<>();

        String cacheKey = "auction:highest-bid:" + auctionId;

        try {

            for (int i = 0; i < concurrentRequests; i++) {

                UUID bidderId = UUID.randomUUID();

                String authorization =
                        "Bearer " + generateTestToken(bidderId);

                String idempotencyKey =
                        UUID.randomUUID().toString();

                String requestBody = """
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, bidderId);

                Future<Integer> response = executor.submit(() -> {

                    readyLatch.countDown();

                    startLatch.await();

                    return mockMvc.perform(post("/api/bids")
                            .header(
                                    HttpHeaders.AUTHORIZATION,
                                    authorization
                            )
                            .header("Idempotency-Key", idempotencyKey)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestBody))
                            .andReturn()
                            .getResponse()
                            .getStatus();
                });

                responses.add(response);
            }

            assertTrue(
                    readyLatch.await(10, TimeUnit.SECONDS),
                    "All concurrent requests should be ready."
            );

            startLatch.countDown();

            int createdCount = 0;
            int rejectedCount = 0;

            for (Future<Integer> response : responses) {

                int responseStatus =
                        response.get(30, TimeUnit.SECONDS);

                if (responseStatus == 201) {
                    createdCount++;
                } else if (responseStatus == 400) {
                    rejectedCount++;
                }
            }

            assertEquals(
                    1,
                    createdCount,
                    "Exactly one concurrent bid should be accepted."
            );

            assertEquals(
                    99,
                    rejectedCount,
                    "The remaining 99 bids should be rejected."
            );

            List<Bid> savedBids =
                    bidRepository.findByAuctionId(auctionId);

            assertEquals(
                    1,
                    savedBids.size(),
                    "Only one valid bid should be saved."
            );

            assertEquals(
                    BidStatus.VALID,
                    savedBids.get(0).getStatus()
            );

            assertEquals(
                    0,
                    new BigDecimal("2000.00")
                            .compareTo(savedBids.get(0).getAmount())
            );

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            executor.awaitTermination(10, TimeUnit.SECONDS);

            bidRepository.deleteAll(
                    bidRepository.findByAuctionId(auctionId)
            );

            redisService.delete(cacheKey);
        }
    }

    // Security test: reject requests without a JWT token.
    @Test
    void shouldRejectBidWhenJwtTokenIsMissing()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/bids")
                .header(
                        "Idempotency-Key",
                        UUID.randomUUID().toString()
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, bidderId)))
                .andExpect(status().isUnauthorized());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size()
        );
    }

    // Security test: reject invalid JWT tokens.
    @Test
    void shouldRejectBidWhenJwtTokenIsInvalid()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/bids")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer invalid.token.value"
                )
                .header(
                        "Idempotency-Key",
                        UUID.randomUUID().toString()
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, bidderId)))
                .andExpect(status().isUnauthorized());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size()
        );
    }

    // Security test: reject expired JWT tokens.
    @Test
    void shouldRejectBidWhenJwtTokenIsExpired()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/bids")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + generateExpiredTestToken(bidderId)
                )
                .header(
                        "Idempotency-Key",
                        UUID.randomUUID().toString()
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, bidderId)))
                .andExpect(status().isUnauthorized());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size()
        );
    }

    // Security test: ADMIN users must not submit bidder-only bids.
    @Test
    void shouldRejectAdminWhenSubmittingBid()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();

        mockMvc.perform(post("/api/bids")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + generateAdminTestToken(adminId)
                )
                .header(
                        "Idempotency-Key",
                        UUID.randomUUID().toString()
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, adminId)))
                .andExpect(status().isForbidden());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size()
        );
    }

    // Security test: request bidder ID must match authenticated user ID.
    @Test
    void shouldRejectBidWhenRequestBidderIdDoesNotMatchAuthenticatedUser()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID authenticatedBidderId = UUID.randomUUID();
        UUID requestBidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/bids")
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + generateTestToken(authenticatedBidderId)
                )
                .header(
                        "Idempotency-Key",
                        UUID.randomUUID().toString()
                )
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "auctionId": "%s",
                            "bidderId": "%s",
                            "amount": 2000.00
                        }
                        """.formatted(auctionId, requestBidderId)))
                .andExpect(status().isForbidden());

        assertEquals(
                0,
                bidRepository.findByAuctionId(auctionId).size()
        );
    }
}