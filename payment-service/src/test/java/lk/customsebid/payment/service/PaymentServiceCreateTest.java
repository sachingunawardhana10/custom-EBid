package lk.customsebid.payment.service;

import lk.customsebid.payment.dto.CreatePaymentRequest;
import lk.customsebid.payment.dto.PaymentResponse;
import lk.customsebid.payment.entity.Payment;
import lk.customsebid.payment.entity.PaymentMethod;
import lk.customsebid.payment.entity.PaymentStatus;
import lk.customsebid.payment.exception.PaymentNotFoundException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceCreateTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentEventPublisher paymentEventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void createPayment_savesPendingPaymentAndSendsInitiatedEvent() {
        UUID auctionId = UUID.randomUUID();
        UUID winnerId = UUID.randomUUID();
        CreatePaymentRequest request = new CreatePaymentRequest(
                auctionId, winnerId, new BigDecimal("1500.00"), PaymentMethod.MOCK);

        // save() gives back the same payment it got
        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        PaymentResponse response = paymentService.createPayment(request);

        assertThat(response.auctionId()).isEqualTo(auctionId);
        assertThat(response.winnerId()).isEqualTo(winnerId);
        assertThat(response.amount()).isEqualByComparingTo("1500.00");
        assertThat(response.status()).isEqualTo(PaymentStatus.PENDING);
        verify(paymentEventPublisher).publish(eq(KafkaTopics.PAYMENT_INITIATED), any(Payment.class));
    }

    @Test
    void createPayment_usesMockWhenNoMethodGiven() {
        CreatePaymentRequest request = new CreatePaymentRequest(
                UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("200.00"), null);

        when(paymentRepository.save(any(Payment.class))).thenAnswer(call -> call.getArgument(0));

        PaymentResponse response = paymentService.createPayment(request);

        assertThat(response.paymentMethod()).isEqualTo(PaymentMethod.MOCK);
    }

    @Test
    void getPaymentById_throwsWhenPaymentDoesNotExist() {
        UUID id = UUID.randomUUID();
        when(paymentRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.getPaymentById(id))
                .isInstanceOf(PaymentNotFoundException.class);
    }
}
