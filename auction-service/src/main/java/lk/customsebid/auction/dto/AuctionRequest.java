package lk.customsebid.auction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AuctionRequest(

        @NotNull(message = "Item ID is required")
        UUID itemId,

        @NotNull(message = "Starting price is required")
        @DecimalMin(value = "0.01", message = "Starting price must be greater than zero")
        BigDecimal startingPrice,

        @NotNull(message = "Minimum increment is required")
        @DecimalMin(value = "0.01", message = "Minimum increment must be greater than zero")
        BigDecimal minimumIncrement,

        @NotNull(message = "Start time is required")
        Instant startTime,

        @NotNull(message = "End time is required")
        Instant endTime

) {
}
