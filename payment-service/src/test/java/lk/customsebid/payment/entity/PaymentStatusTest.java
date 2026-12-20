package lk.customsebid.payment.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentStatusTest {

    @Test
    void pendingCanMoveToProcessingOrCancelled() {
        assertThat(PaymentStatus.PENDING.canTransitionTo(PaymentStatus.PROCESSING)).isTrue();
        assertThat(PaymentStatus.PENDING.canTransitionTo(PaymentStatus.CANCELLED)).isTrue();
        assertThat(PaymentStatus.PENDING.canTransitionTo(PaymentStatus.SUCCESS)).isFalse();
        assertThat(PaymentStatus.PENDING.canTransitionTo(PaymentStatus.FAILED)).isFalse();
    }

    @Test
    void processingCanMoveToSuccessOrFailed() {
        assertThat(PaymentStatus.PROCESSING.canTransitionTo(PaymentStatus.SUCCESS)).isTrue();
        assertThat(PaymentStatus.PROCESSING.canTransitionTo(PaymentStatus.FAILED)).isTrue();
        assertThat(PaymentStatus.PROCESSING.canTransitionTo(PaymentStatus.CANCELLED)).isFalse();
        assertThat(PaymentStatus.PROCESSING.canTransitionTo(PaymentStatus.PENDING)).isFalse();
    }

    @Test
    void finalStatusesCannotMove() {
        for (PaymentStatus next : PaymentStatus.values()) {
            assertThat(PaymentStatus.SUCCESS.canTransitionTo(next)).isFalse();
            assertThat(PaymentStatus.FAILED.canTransitionTo(next)).isFalse();
            assertThat(PaymentStatus.CANCELLED.canTransitionTo(next)).isFalse();
        }
    }
}
