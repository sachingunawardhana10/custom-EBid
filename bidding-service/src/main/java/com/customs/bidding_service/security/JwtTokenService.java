
package com.customs.bidding_service.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;

import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class JwtTokenService {

    private static final Set<String> SUPPORTED_ALGORITHMS =
            Set.of("HS256", "HS384", "HS512");

    private static final Set<String> ALLOWED_ROLES =
            Set.of(
                    "ROLE_ADMIN",
                    "ROLE_AUCTION_OFFICER",
                    "ROLE_BIDDER"
            );

    private final JwtProperties jwtProperties;

    public JwtTokenService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    public AuthenticatedUser validateToken(String token) {

        if (token == null || token.isBlank()) {
            throw new JwtException("JWT token is missing.");
        }

        String configuredAlgorithm = jwtProperties.getAlgorithm();

        if (!SUPPORTED_ALGORITHMS.contains(configuredAlgorithm)) {
            throw new IllegalStateException(
                    "Unsupported JWT algorithm configuration."
            );
        }

        String secret = jwtProperties.getSecret();

        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT secret is not configured."
            );
        }

        byte[] keyBytes;

        try {
            keyBytes = jwtProperties.isSecretBase64()
                    ? Base64.getDecoder().decode(secret)
                    : secret.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException(
                    "JWT secret encoding is invalid."
            );
        }

        int minimumKeyLength = switch (configuredAlgorithm) {
            case "HS256" -> 32;
            case "HS384" -> 48;
            case "HS512" -> 64;
            default -> throw new IllegalStateException(
                    "Unsupported JWT algorithm."
            );
        };

        if (keyBytes.length < minimumKeyLength) {
            throw new IllegalStateException(
                    "JWT secret does not meet the configured algorithm's minimum key length."
            );
        }

        String keyAlgorithm = switch (configuredAlgorithm) {
            case "HS256" -> "HmacSHA256";
            case "HS384" -> "HmacSHA384";
            case "HS512" -> "HmacSHA512";
            default -> throw new IllegalStateException(
                    "Unsupported JWT algorithm."
            );
        };

        SecretKey signingKey =
                new SecretKeySpec(keyBytes, keyAlgorithm);

        Jws<Claims> parsedToken = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token);

        String actualAlgorithm =
                parsedToken.getHeader().getAlgorithm();

        if (!configuredAlgorithm.equals(actualAlgorithm)) {
            throw new JwtException(
                    "JWT signing algorithm does not match configuration."
            );
        }

        Claims claims = parsedToken.getPayload();

        String subject = claims.getSubject();

        if (subject == null || subject.isBlank()) {
            throw new JwtException("JWT subject is missing.");
        }

        String userIdValue = claims.get("userId", String.class);

        if (userIdValue == null || userIdValue.isBlank()) {
            throw new JwtException("JWT userId claim is missing.");
        }

        UUID userId;

        try {
            userId = UUID.fromString(userIdValue);
        } catch (IllegalArgumentException exception) {
            throw new JwtException("JWT userId is not a valid UUID.");
        }

        Object rolesClaim = claims.get("roles");

        if (!(rolesClaim instanceof List<?> roleValues)) {
            throw new JwtException("JWT roles claim is invalid.");
        }

        List<String> roles = roleValues.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .toList();

        if (roles.isEmpty()
                || !ALLOWED_ROLES.containsAll(roles)) {
            throw new JwtException("JWT roles are invalid.");
        }

        return new AuthenticatedUser(
                userId,
                subject,
                roles
        );
    }

    public record AuthenticatedUser(
            UUID userId,
            String subject,
            List<String> roles
    ) {
    }
}
