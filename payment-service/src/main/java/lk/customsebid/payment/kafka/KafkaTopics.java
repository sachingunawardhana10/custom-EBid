package lk.customsebid.payment.kafka;

public final class KafkaTopics {

    // published by the auction service (Member 3), payment service listens to it
    public static final String WINNER_DECLARED = "winner-declared";

    // published by the payment service
    public static final String PAYMENT_INITIATED = "payment-initiated";
    public static final String PAYMENT_COMPLETED = "payment-completed";
    public static final String PAYMENT_FAILED = "payment-failed";

    private KafkaTopics() {
    }
}
