
package com.customs.bidding_service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.repository.AuctionResultRepository;
import com.customs.bidding_service.repository.BidRepository;

import io.jsonwebtoken.Jwts;

import org.json.JSONObject;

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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "JWT_SECRET=0123456789abcdef0123456789abcdef",
        "JWT_ALGORITHM=HS256",
        "JWT_SECRET_BASE64=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("mock-auction")
class WinnerDeterminationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private AuctionResultRepository auctionResultRepository;

    @MockitoBean
    private AuctionServiceClient auctionServiceClient;

    private String authorizationToken;

    private static final String TEST_SECRET =
            "0123456789abcdef0123456789abcdef";

    private SecretKey getTestSigningKey() {

        return new SecretKeySpec(
                TEST_SECRET.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );
    }

    private String generateTestToken() {

        Instant now = Instant.now();

        return Jwts.builder()
                .subject("test-bidder")
                .claim("userId", UUID.randomUUID().toString())
                .claim("roles", List.of("ROLE_BIDDER"))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(getTestSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    private MockHttpServletRequestBuilder authenticatedGet(
            UUID auctionId
    ) {

        return get(
                "/api/auctions/{auctionId}/result",
                auctionId
        )
                .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + authorizationToken
                )
                .accept(MediaType.APPLICATION_JSON);
    }

    @BeforeEach
    void setUpAuctionServiceMock() {

        authorizationToken = generateTestToken();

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

    private void mockEndedAuction(UUID auctionId) {

        Instant now = Instant.now();

        AuctionServiceClient.AuctionDetails endedAuction =
                new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ENDED",
                        new BigDecimal("1000.00"),
                        new BigDecimal("1000.00"),
                        now.minusSeconds(7200),
                        now.minusSeconds(3600)
                );

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(endedAuction);
    }

    private Bid createBid(
            UUID auctionId,
            UUID bidderId,
            String amount,
            BidStatus status
    ) {

        Bid bid = new Bid();

        bid.setAuctionId(auctionId);
        bid.setBidderId(bidderId);
        bid.setAmount(new BigDecimal(amount));
        bid.setStatus(status);

        return bidRepository.save(bid);
    }

    private Bid createBidWithCreatedAt(
            UUID auctionId,
            UUID bidderId,
            String amount,
            BidStatus status,
            LocalDateTime createdAt
    ) throws Exception {

        Bid bid = new Bid();

        bid.setAuctionId(auctionId);
        bid.setBidderId(bidderId);
        bid.setAmount(new BigDecimal(amount));
        bid.setStatus(status);

        Field createdAtField =
                Bid.class.getDeclaredField("createdAt");

        createdAtField.setAccessible(true);
        createdAtField.set(bid, createdAt);

        return bidRepository.save(bid);
    }

    private void cleanUpAuction(UUID auctionId) {

        auctionResultRepository.findByAuctionId(auctionId)
                .ifPresent(auctionResultRepository::delete);

        bidRepository.deleteAll(
                bidRepository.findByAuctionId(auctionId)
        );
    }

    @Test
    void shouldDetermineWinnerUsingHighestValidBid()
            throws Exception {

        UUID auctionId = UUID.randomUUID();

        UUID firstBidderId = UUID.randomUUID();
        UUID winningBidderId = UUID.randomUUID();
        UUID rejectedBidderId = UUID.randomUUID();

        try {

            mockEndedAuction(auctionId);

            createBid(
                    auctionId,
                    firstBidderId,
                    "2000.00",
                    BidStatus.VALID
            );

            Bid winningBid = createBid(
                    auctionId,
                    winningBidderId,
                    "3000.00",
                    BidStatus.VALID
            );

            createBid(
                    auctionId,
                    rejectedBidderId,
                    "5000.00",
                    BidStatus.OUTBID
            );

            MvcResult response = mockMvc.perform(
                    authenticatedGet(auctionId)
            ).andReturn();

            assertEquals(
                    200,
                    response.getResponse().getStatus()
            );

            JSONObject responseJson =
                    new JSONObject(
                            response.getResponse().getContentAsString()
                    );

            assertEquals(
                    auctionId.toString(),
                    responseJson.getString("auctionId")
            );

            assertEquals(
                    winningBidderId.toString(),
                    responseJson.getString("winnerId")
            );

            assertEquals(
                    winningBid.getId().toString(),
                    responseJson.getString("winningBidId")
            );

            assertEquals(
                    0,
                    new BigDecimal(
                            responseJson.getString("winningAmount")
                    ).compareTo(new BigDecimal("3000.00"))
            );

            assertEquals(
                    "PENDING_PAYMENT",
                    responseJson.getString("status")
            );

            AuctionResult savedResult =
                    auctionResultRepository.findByAuctionId(auctionId)
                            .orElseThrow();

            assertEquals(
                    winningBidderId,
                    savedResult.getWinnerId()
            );

            assertEquals(
                    winningBid.getId(),
                    savedResult.getWinningBidId()
            );

            assertEquals(
                    0,
                    savedResult.getWinningAmount()
                            .compareTo(new BigDecimal("3000.00"))
            );

        } finally {

            cleanUpAuction(auctionId);
        }
    }

    @Test
    void shouldReturnSameResultForConcurrentWinnerRequests()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch readyLatch =
                new CountDownLatch(2);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        try {

            mockEndedAuction(auctionId);

            createBid(
                    auctionId,
                    bidderId,
                    "4000.00",
                    BidStatus.VALID
            );

            Future<MvcResult> firstRequest =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        startLatch.await();

                        return mockMvc.perform(
                                authenticatedGet(auctionId)
                        ).andReturn();
                    });

            Future<MvcResult> secondRequest =
                    executor.submit(() -> {

                        readyLatch.countDown();

                        startLatch.await();

                        return mockMvc.perform(
                                authenticatedGet(auctionId)
                        ).andReturn();
                    });

            assertTrue(
                    readyLatch.await(10, TimeUnit.SECONDS),
                    "Both requests should be ready."
            );

            startLatch.countDown();

            MvcResult firstResponse =
                    firstRequest.get(30, TimeUnit.SECONDS);

            MvcResult secondResponse =
                    secondRequest.get(30, TimeUnit.SECONDS);

            assertEquals(
                    200,
                    firstResponse.getResponse().getStatus()
            );

            assertEquals(
                    200,
                    secondResponse.getResponse().getStatus()
            );

            JSONObject firstJson =
                    new JSONObject(
                            firstResponse.getResponse()
                                    .getContentAsString()
                    );

            JSONObject secondJson =
                    new JSONObject(
                            secondResponse.getResponse()
                                    .getContentAsString()
                    );

            assertEquals(
                    firstJson.getString("auctionId"),
                    secondJson.getString("auctionId")
            );

            assertEquals(
                    firstJson.getString("winnerId"),
                    secondJson.getString("winnerId")
            );

            assertEquals(
                    firstJson.getString("winningBidId"),
                    secondJson.getString("winningBidId")
            );

            assertEquals(
                    0,
                    new BigDecimal(
                            firstJson.getString("winningAmount")
                    ).compareTo(
                            new BigDecimal(
                                    secondJson.getString("winningAmount")
                            )
                    ),
                    "Both requests should return the same winning amount."
            );

            assertEquals(
                    firstJson.getString("status"),
                    secondJson.getString("status")
            );

            List<AuctionResult> results =
                    auctionResultRepository.findAll()
                            .stream()
                            .filter(result ->
                                    result.getAuctionId().equals(auctionId)
                            )
                            .toList();

            assertEquals(
                    1,
                    results.size(),
                    "Only one result should exist for this auction."
            );

            assertEquals(
                    bidderId,
                    results.get(0).getWinnerId()
            );

            assertEquals(
                    0,
                    results.get(0).getWinningAmount()
                            .compareTo(new BigDecimal("4000.00"))
            );

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            executor.awaitTermination(10, TimeUnit.SECONDS);

            cleanUpAuction(auctionId);
        }
    }

    @Test
    void shouldSelectEarliestBidWhenAmountsAreEqual()
            throws Exception {

        UUID auctionId = UUID.randomUUID();

        UUID earliestBidderId = UUID.randomUUID();
        UUID laterBidderId = UUID.randomUUID();

        try {

            mockEndedAuction(auctionId);

            LocalDateTime earliestTime =
                    LocalDateTime.now().minusMinutes(2);

            LocalDateTime laterTime =
                    LocalDateTime.now().minusMinutes(1);

            Bid earliestBid = createBidWithCreatedAt(
                    auctionId,
                    earliestBidderId,
                    "5000.00",
                    BidStatus.VALID,
                    earliestTime
            );

            createBidWithCreatedAt(
                    auctionId,
                    laterBidderId,
                    "5000.00",
                    BidStatus.VALID,
                    laterTime
            );

            MvcResult response = mockMvc.perform(
                    authenticatedGet(auctionId)
            ).andReturn();

            assertEquals(
                    200,
                    response.getResponse().getStatus()
            );

            JSONObject responseJson =
                    new JSONObject(
                            response.getResponse().getContentAsString()
                    );

            assertEquals(
                    earliestBidderId.toString(),
                    responseJson.getString("winnerId")
            );

            assertEquals(
                    earliestBid.getId().toString(),
                    responseJson.getString("winningBidId")
            );

            assertEquals(
                    0,
                    new BigDecimal(
                            responseJson.getString("winningAmount")
                    ).compareTo(new BigDecimal("5000.00"))
            );

            AuctionResult savedResult =
                    auctionResultRepository.findByAuctionId(auctionId)
                            .orElseThrow();

            assertEquals(
                    earliestBidderId,
                    savedResult.getWinnerId()
            );

            assertEquals(
                    earliestBid.getId(),
                    savedResult.getWinningBidId()
            );

        } finally {

            cleanUpAuction(auctionId);
        }
    }

    @Test
    void shouldNotCreateResultWhenNoValidBidsExist()
            throws Exception {

        UUID auctionId = UUID.randomUUID();

        try {

            mockEndedAuction(auctionId);

            createBid(
                    auctionId,
                    UUID.randomUUID(),
                    "5000.00",
                    BidStatus.OUTBID
            );

            createBid(
                    auctionId,
                    UUID.randomUUID(),
                    "6000.00",
                    BidStatus.REJECTED
            );

            mockMvc.perform(
                    authenticatedGet(auctionId)
            )
            .andExpect(status().isNotFound());

            assertFalse(
                    auctionResultRepository.existsByAuctionId(auctionId),
                    "An auction result must not be created without valid bids."
            );

        } finally {

            cleanUpAuction(auctionId);
        }
    }

    @Test
    void shouldReturnNotFoundWhenAuctionDoesNotExist()
            throws Exception {

        UUID auctionId = UUID.randomUUID();

        doThrow(
                HttpClientErrorException.NotFound.create(
                        HttpStatus.NOT_FOUND,
                        "Not Found",
                        HttpHeaders.EMPTY,
                        null,
                        null
                )
        )
        .when(auctionServiceClient)
        .getAuctionDetails(auctionId);

        mockMvc.perform(
                authenticatedGet(auctionId)
        )
        .andExpect(status().isNotFound());

        assertFalse(
                auctionResultRepository.existsByAuctionId(auctionId),
                "No auction result should be created for a missing auction."
        );
    }

    @Test
    void shouldReturnServiceUnavailableWhenAuctionServiceIsDown()
            throws Exception {

        UUID auctionId = UUID.randomUUID();

        doThrow(
                new ResourceAccessException(
                        "Auction Service is unavailable."
                )
        )
        .when(auctionServiceClient)
        .getAuctionDetails(auctionId);

        mockMvc.perform(
                authenticatedGet(auctionId)
        )
        .andExpect(status().isServiceUnavailable());

        assertFalse(
                auctionResultRepository.existsByAuctionId(auctionId),
                "No auction result should be created when Auction Service is unavailable."
        );
    }
}
