package lk.customsebid.payment.exception;

// thrown when an action is not allowed for the payment's current status
public class InvalidPaymentStateException extends RuntimeException {

    public InvalidPaymentStateException(String message) {
        super(message);
    }
}
