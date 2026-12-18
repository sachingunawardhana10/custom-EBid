
package com.customs.bidding_service.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Component
@Profile("real-auction")
public class RealAuctionServiceClient implements AuctionServiceClient {

    private final RestClient restClient;

    public RealAuctionServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${auction.service.base-url:http://localhost:8082}")
            String auctionServiceBaseUrl
    ) {
        this.restClient = restClientBuilder
                .baseUrl(auctionServiceBaseUrl)
                .build();
    }

    @Override
    public AuctionDetails getAuctionDetails(UUID auctionId) {

        if (auctionId == null) {
            throw new IllegalArgumentException("Auction ID is required.");
        }

        AuctionApiResponse response = restClient.get()
                .uri("/api/auctions/{id}", auctionId)
                .retrieve()
                .body(AuctionApiResponse.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Auction Service returned an empty response."
            );
        }

        return new AuctionDetails(
                response.id(),
                response.status(),
                response.startingPrice(),
                response.minimumIncrement(),
                response.startTime(),
                response.endTime()
        );
    }

    private record AuctionApiResponse(
            UUID id,
            String status,
            BigDecimal startingPrice,
            BigDecimal minimumIncrement,
            Instant startTime,
            Instant endTime
    ) {
    }
}
