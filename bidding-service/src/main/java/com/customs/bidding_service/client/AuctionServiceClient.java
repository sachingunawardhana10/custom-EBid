package com.customs.bidding_service.client;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface AuctionServiceClient {

    AuctionDetails getAuctionDetails(UUID auctionId);

    record AuctionDetails(
            UUID auctionId,
            String status,
            BigDecimal startingPrice,
            BigDecimal minimumIncrement,
            Instant startTime,
            Instant endTime
    ) {
    }
}
