package lk.customsebid.payment.kafka;

import com.fasterxml.jackson.annotation.JsonProperty;
import lk.customsebid.payment.entity.Payment;

import java.math.BigDecimal;
import java.util.UUID;

// message the payment service sends to other services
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

    public static PaymentEvent from(Payment payment) {
        return new PaymentEvent(
                payment.getId(),
                payment.getAuctionId(),
                payment.getWinnerId(),
                payment.getAmount());
    }
}
