package lk.customsebid.payment.entity;

// All the states a payment can be in
public enum PaymentStatus {
    PENDING,
    PROCESSING,
    SUCCESS,
    FAILED,
    CANCELLED;

    // which status this one is allowed to move to
    public boolean canTransitionTo(PaymentStatus next) {
        switch (this) {
            case PENDING:
                return next == PROCESSING || next == CANCELLED;
            case PROCESSING:
                return next == SUCCESS || next == FAILED;
            default:
                // SUCCESS, FAILED and CANCELLED are final
                return false;
        }
    }
}
