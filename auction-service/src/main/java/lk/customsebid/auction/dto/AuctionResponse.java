package lk.customsebid.auction.dto;

import lk.customsebid.auction.enums.AuctionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AuctionResponse(

        UUID id,

        UUID itemId,

        BigDecimal startingPrice,

        BigDecimal minimumIncrement,

        Instant startTime,

        Instant endTime,

        AuctionStatus status,

        UUID createdBy,

        Instant createdAt,

        Instant updatedAt

) {
}
