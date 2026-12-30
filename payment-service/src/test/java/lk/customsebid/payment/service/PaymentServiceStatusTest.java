package lk.customsebid.payment.service;

import lk.customsebid.payment.dto.PaymentResponse;
import lk.customsebid.payment.dto.ProcessPaymentRequest;
import lk.customsebid.payment.entity.Payment;
import lk.customsebid.payment.entity.PaymentStatus;
import lk.customsebid.payment.exception.InvalidPaymentStateException;
import lk.customsebid.payment.kafka.PaymentEventPublisher;
import lk.customsebid.payment.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceStatusTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentEventPublisher paymentEventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    private Payment paymentWithStatus(PaymentStatus status) {
        Payment payment = new Payment();
        payment.setAuctionId(UUID.randomUUID());
        payment.setWinnerId(UUID.randomUUID());
        payment.setAmount(new BigDecimal("1500.00"));
        payment.setStatus(status);
        return payment;
    }

    @Test
    void cancelPayment_pendingBecomesCancelled() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(paymentWithStatus(PaymentStatus.PENDING)));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        PaymentResponse response = paymentService.cancelPayment(id);

        assertThat(response.status()).isEqualTo(PaymentStatus.CANCELLED);
    }

    @Test
    void cancelPayment_alreadyCancelledIsReturnedAgain() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(paymentWithStatus(PaymentStatus.CANCELLED)));

        PaymentResponse response = paymentService.cancelPayment(id);

        assertThat(response.status()).isEqualTo(PaymentStatus.CANCELLED);
        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void cancelPayment_paidPaymentCannotBeCancelled() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(paymentWithStatus(PaymentStatus.SUCCESS)));

        assertThatThrownBy(() -> paymentService.cancelPayment(id))
                .isInstanceOf(InvalidPaymentStateException.class);
    }

    @Test
    void processPayment_cancelledPaymentCannotBeProcessed() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(paymentWithStatus(PaymentStatus.CANCELLED)));

        assertThatThrownBy(() -> paymentService.processPayment(id, new ProcessPaymentRequest(false)))
                .isInstanceOf(InvalidPaymentStateException.class);
        verifyNoInteractions(paymentEventPublisher);
    }

    @Test
    void processPayment_alreadyPaidIsNotPaidTwice() {
        UUID id = UUID.randomUUID();
        Payment paid = paymentWithStatus(PaymentStatus.SUCCESS);
        paid.setTransactionReference("MOCK-first");
        when(paymentRepository.findById(id)).thenReturn(Optional.of(paid));

        PaymentResponse response = paymentService.processPayment(id, new ProcessPaymentRequest(false));

        assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(response.transactionReference()).isEqualTo("MOCK-first");
        verify(paymentRepository, never()).save(any(Payment.class));
        verifyNoInteractions(paymentEventPublisher);
    }

    @Test
    void processPayment_failedPaymentCannotBeProcessedAgain() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(paymentWithStatus(PaymentStatus.FAILED)));

        assertThatThrownBy(() -> paymentService.processPayment(id, new ProcessPaymentRequest(false)))
                .isInstanceOf(InvalidPaymentStateException.class);
    }
}
