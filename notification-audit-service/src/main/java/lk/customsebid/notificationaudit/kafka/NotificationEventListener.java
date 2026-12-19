package lk.customsebid.notificationaudit.kafka;

import lk.customsebid.notificationaudit.entity.NotificationType;
import lk.customsebid.notificationaudit.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private final NotificationService notificationService;

    public NotificationEventListener(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // tell the winner that they won the auction
    @KafkaListener(
            topics = KafkaTopics.WINNER_DECLARED,
            properties = "spring.json.value.default.type=lk.customsebid.notificationaudit.kafka.WinnerDeclaredEvent"
    )
    public void onWinnerDeclared(WinnerDeclaredEvent event) {
        log.info("WinnerDeclared received for auction {}", event.auctionId());

        notificationService.createNotification(
                event.winnerId(),
                NotificationType.AUCTION_WON,
                "You won the auction",
                "You won auction " + event.auctionId() + " with a bid of " + event.winningAmount()
                        + ". Please complete the payment.");
    }

    // tell the winner that the payment went through
    @KafkaListener(
            topics = KafkaTopics.PAYMENT_COMPLETED,
            properties = "spring.json.value.default.type=lk.customsebid.notificationaudit.kafka.PaymentEvent"
    )
    public void onPaymentCompleted(PaymentEvent event) {
        log.info("PaymentCompleted received for payment {}", event.paymentId());

        notificationService.createNotification(
                event.winnerId(),
                NotificationType.PAYMENT_COMPLETED,
                "Payment completed",
                "Payment completed successfully for auction " + event.auctionId()
                        + ". Amount: " + event.amount());
    }

    // tell the winner that the payment did not go through
    @KafkaListener(
            topics = KafkaTopics.PAYMENT_FAILED,
            properties = "spring.json.value.default.type=lk.customsebid.notificationaudit.kafka.PaymentEvent"
    )
    public void onPaymentFailed(PaymentEvent event) {
        log.info("PaymentFailed received for payment {}", event.paymentId());

        notificationService.createNotification(
                event.winnerId(),
                NotificationType.PAYMENT_FAILED,
                "Payment failed",
                "Payment failed for auction " + event.auctionId() + ". Please try again.");
    }
}
