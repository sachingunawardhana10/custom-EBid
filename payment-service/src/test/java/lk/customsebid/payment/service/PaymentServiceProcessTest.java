package lk.customsebid.payment.service;

import lk.customsebid.payment.dto.PaymentResponse;
import lk.customsebid.payment.dto.ProcessPaymentRequest;
import lk.customsebid.payment.entity.Payment;
import lk.customsebid.payment.entity.PaymentStatus;
import lk.customsebid.payment.kafka.KafkaTopics;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceProcessTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentEventPublisher paymentEventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    // a new payment waiting to be paid
    private Payment pendingPayment() {
        Payment payment = new Payment();
        payment.setAuctionId(UUID.randomUUID());
        payment.setWinnerId(UUID.randomUUID());
        payment.setAmount(new BigDecimal("1500.00"));
        payment.setStatus(PaymentStatus.PENDING);
        return payment;
    }

    @Test
    void processPayment_successMarksPaidAndSendsCompletedEvent() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(pendingPayment()));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        PaymentResponse response = paymentService.processPayment(id, new ProcessPaymentRequest(false));

        assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS);
        assertThat(response.transactionReference()).startsWith("MOCK-");
        verify(paymentEventPublisher).publish(eq(KafkaTopics.PAYMENT_COMPLETED), any(Payment.class));
        verify(paymentEventPublisher, never()).publish(eq(KafkaTopics.PAYMENT_FAILED), any(Payment.class));
    }

    @Test
    void processPayment_noBodyStillSucceeds() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(pendingPayment()));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        PaymentResponse response = paymentService.processPayment(id, null);

        assertThat(response.status()).isEqualTo(PaymentStatus.SUCCESS);
    }

    @Test
    void processPayment_simulatedFailureMarksFailedAndSendsFailedEvent() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.of(pendingPayment()));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        PaymentResponse response = paymentService.processPayment(id, new ProcessPaymentRequest(true));

        assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
        assertThat(response.transactionReference()).isNull();
        verify(paymentEventPublisher).publish(eq(KafkaTopics.PAYMENT_FAILED), any(Payment.class));
        verify(paymentEventPublisher, never()).publish(eq(KafkaTopics.PAYMENT_COMPLETED), any(Payment.class));
    }
}
