package lk.customsebid.payment.kafka;

import lk.customsebid.payment.entity.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class PaymentEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public PaymentEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // auction id is the key, so all messages of one auction stay in order
    public void publish(String topic, Payment payment) {
        PaymentEvent event = PaymentEvent.from(payment);
        kafkaTemplate.send(topic, payment.getAuctionId().toString(), event);
        log.info("Sent {} for payment {}", topic, payment.getId());
    }
}
