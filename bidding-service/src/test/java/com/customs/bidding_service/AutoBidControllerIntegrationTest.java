
package com.customs.bidding_service;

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
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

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
}
