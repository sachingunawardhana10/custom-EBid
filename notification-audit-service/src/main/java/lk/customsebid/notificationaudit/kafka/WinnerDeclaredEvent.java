package lk.customsebid.notificationaudit.kafka;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

// message the auction service sends when an auction has a winner
public record WinnerDeclaredEvent(

        @JsonProperty("auction_id")
        UUID auctionId,

        @JsonProperty("winner_id")
        UUID winnerId,

        @JsonProperty("winning_bid_id")
        UUID winningBidId,

        @JsonProperty("winning_amount")
        BigDecimal winningAmount

) {
}
