package lk.customsebid.payment.kafka;

import lk.customsebid.payment.dto.CreatePaymentRequest;
import lk.customsebid.payment.repository.PaymentRepository;
import lk.customsebid.payment.service.PaymentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class WinnerDeclaredListener {

    private static final Logger log = LoggerFactory.getLogger(WinnerDeclaredListener.class);

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;

    public WinnerDeclaredListener(PaymentService paymentService, PaymentRepository paymentRepository) {
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
    }

    @KafkaListener(topics = KafkaTopics.WINNER_DECLARED)
    public void onWinnerDeclared(WinnerDeclaredEvent event) {
        log.info("WinnerDeclared received for auction {}", event.auctionId());

        // the same message can come twice, do not make two payments
        if (paymentRepository.existsByAuctionId(event.auctionId())) {
            log.info("Payment already exists for auction {}, skipping", event.auctionId());
            return;
        }

        CreatePaymentRequest request = new CreatePaymentRequest(
                event.auctionId(),
                event.winnerId(),
                event.winningAmount(),
                null);
        paymentService.createPayment(request);
    }
}
