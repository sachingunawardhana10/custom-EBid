
package com.customs.bidding_service;

import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidType;
import com.customs.bidding_service.repository.AutoBidRepository;
import com.customs.bidding_service.repository.BidRepository;
import com.customs.bidding_service.service.AutoBiddingEngineService;

import io.jsonwebtoken.Jwts;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doNothing;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "JWT_SECRET=0123456789abcdef0123456789abcdef",
        "JWT_ALGORITHM=HS256",
        "JWT_SECRET_BASE64=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("mock-auction")
class AutoBidControllerIntegrationTest {

    private static final String TEST_JWT_SECRET =
            "0123456789abcdef0123456789abcdef";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AutoBidRepository autoBidRepository;

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    private AutoBiddingEngineService autoBiddingEngineService;

    private String generateToken(UUID userId, String role) {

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
                .subject("test-user")
                .claim("userId", userId.toString())
                .claim("roles", List.of(role))
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    private String generateExpiredToken(UUID userId) {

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
                .subject("test-user")
                .claim("userId", userId.toString())
                .claim("roles", List.of("ROLE_BIDDER"))
                .issuedAt(issuedAt)
                .expiration(expiration)
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    private String validRequestBody(UUID auctionId, UUID bidderId) {

        return """
                {
                    "auctionId": "%s",
                    "bidderId": "%s",
                    "maximumAmount": 30000.00
                }
                """.formatted(auctionId, bidderId);
    }

    @Test
    void shouldRejectAutoBidWhenJwtTokenIsMissing()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/auto-bids")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody(auctionId, bidderId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAutoBidWhenJwtTokenIsInvalid()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/auto-bids")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer invalid.token.value"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody(auctionId, bidderId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAutoBidWhenJwtTokenIsExpired()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID bidderId = UUID.randomUUID();

        mockMvc.perform(post("/api/auto-bids")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + generateExpiredToken(bidderId)
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody(auctionId, bidderId)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAutoBidCreationForAdmin()
            throws Exception {

        UUID auctionId = UUID.randomUUID();
        UUID adminId = UUID.randomUUID();

        mockMvc.perform(post("/api/auto-bids")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + generateToken(
                                        adminId,
                                        "ROLE_ADMIN"
                                )
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody(auctionId, adminId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldGiveFirstBidPriorityToEarlierAutoBidWhenMaximumAmountsAreEqual()
            throws Exception {

        // Arrange: Create a unique auction and two bidders.
        UUID auctionId = UUID.randomUUID();

        UUID firstBidderId = UUID.randomUUID();
        UUID secondBidderId = UUID.randomUUID();

        // Temporarily prevent automatic processing
        // while both configurations are being created.
        doNothing()
                .when(autoBiddingEngineService)
                .processAutomaticBids(auctionId);

        // Act 1: First bidder creates an AutoBid.
        mockMvc.perform(post("/api/auto-bids")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + generateToken(
                                        firstBidderId,
                                        "ROLE_BIDDER"
                                )
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody(
                                auctionId,
                                firstBidderId
                        )))
                .andExpect(status().isCreated());

        // Ensure the first configuration has an earlier creation time.
        Thread.sleep(50);

        // Act 2: Second bidder creates an AutoBid.
        mockMvc.perform(post("/api/auto-bids")
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + generateToken(
                                        secondBidderId,
                                        "ROLE_BIDDER"
                                )
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestBody(
                                auctionId,
                                secondBidderId
                        )))
                .andExpect(status().isCreated());

        // Assert 1: Both configurations must be persisted.
        AutoBid firstAutoBid = autoBidRepository
                .findByAuctionIdAndBidderId(
                        auctionId,
                        firstBidderId
                )
                .orElseThrow();

        AutoBid secondAutoBid = autoBidRepository
                .findByAuctionIdAndBidderId(
                        auctionId,
                        secondBidderId
                )
                .orElseThrow();

        assertNotNull(firstAutoBid.getId());
        assertNotNull(secondAutoBid.getId());

        assertEquals(
                0,
                firstAutoBid.getMaximumAmount().compareTo(
                        secondAutoBid.getMaximumAmount()
                )
        );

        assertTrue(
                firstAutoBid.getCreatedAt()
                        .isBefore(secondAutoBid.getCreatedAt()),
                "First bidder's AutoBid must be created earlier."
        );

        // Act 3: Execute the real automatic bidding engine.
        doCallRealMethod()
                .when(autoBiddingEngineService)
                .processAutomaticBids(auctionId);

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.execute(status -> {

            autoBiddingEngineService.processAutomaticBids(auctionId);

            return null;
        });

        // Assert 2: Automatic bids must have been created.
        List<Bid> automaticBids = bidRepository
                .findByAuctionId(auctionId)
                .stream()
                .filter(bid -> bid.getBidType() == BidType.AUTOMATIC)
                .toList();

        assertTrue(
                !automaticBids.isEmpty(),
                "Automatic bids should be generated."
        );

        // The starting-price bid is the first bid in this new auction.
        Bid firstAutomaticBid = automaticBids.stream()
                .min(Comparator.comparing(Bid::getAmount))
                .orElseThrow();

        // Assert 3: Earlier AutoBid configuration gets first-bid priority.
        assertEquals(
                firstBidderId,
                firstAutomaticBid.getBidderId(),
                "The earlier AutoBid configuration should place the first automatic bid."
        );

        assertEquals(
                0,
                firstAutomaticBid.getAmount().compareTo(
                        new BigDecimal("1000.00")
                ),
                "The first automatic bid should equal the auction starting price."
        );
    }
}
