package lk.customsebid.notificationaudit.kafka;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

// message the payment service sends after a payment is completed or failed
public record PaymentEvent(

        @JsonProperty("payment_id")
        UUID paymentId,

        @JsonProperty("auction_id")
        UUID auctionId,

        @JsonProperty("winner_id")
        UUID winnerId,

        @JsonProperty("amount")
        BigDecimal amount

) {
}
