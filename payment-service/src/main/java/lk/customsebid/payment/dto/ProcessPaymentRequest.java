package lk.customsebid.payment.dto;

// optional body for processing a payment
// simulateFailure = true makes the mock payment fail (for testing)
public record ProcessPaymentRequest(

        boolean simulateFailure

) {
}
