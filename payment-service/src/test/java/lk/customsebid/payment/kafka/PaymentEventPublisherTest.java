package lk.customsebid.payment.kafka;

import lk.customsebid.payment.entity.Payment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PaymentEventPublisherTest {

    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    @InjectMocks
    private PaymentEventPublisher publisher;

    private Payment payment() {
        Payment payment = new Payment();
        payment.setAuctionId(UUID.randomUUID());
        payment.setWinnerId(UUID.randomUUID());
        payment.setAmount(new BigDecimal("1500.00"));
        return payment;
    }

    private void checkSent(String topic) {
        Payment payment = payment();

        publisher.publish(topic, payment);

        // auction id must be the key, and the event must carry the payment data
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate).send(eq(topic), eq(payment.getAuctionId().toString()), captor.capture());
        PaymentEvent event = (PaymentEvent) captor.getValue();
        assertThat(event.auctionId()).isEqualTo(payment.getAuctionId());
        assertThat(event.winnerId()).isEqualTo(payment.getWinnerId());
        assertThat(event.amount()).isEqualByComparingTo("1500.00");
    }

    @Test
    void publish_sendsPaymentInitiated() {
        checkSent(KafkaTopics.PAYMENT_INITIATED);
    }

    @Test
    void publish_sendsPaymentCompleted() {
        checkSent(KafkaTopics.PAYMENT_COMPLETED);
    }

    @Test
    void publish_sendsPaymentFailed() {
        checkSent(KafkaTopics.PAYMENT_FAILED);
    }
}
