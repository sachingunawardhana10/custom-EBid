
package com.customs.bidding_service.client;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
@Profile("mock-auction")
public class MockAuctionServiceClient implements AuctionServiceClient {

    @Override
    public AuctionDetails getAuctionDetails(UUID auctionId) {

        if (auctionId == null) {
            throw new IllegalArgumentException("Auction ID is required.");
        }

        // Temporary testing data only.
        Instant now = Instant.now();

        return new AuctionDetails(
                auctionId,
                "ACTIVE",
                new BigDecimal("1000.00"),
                new BigDecimal("1000.00"),
                now.minusSeconds(3600),
                now.plusSeconds(3600)
        );
    }
}
