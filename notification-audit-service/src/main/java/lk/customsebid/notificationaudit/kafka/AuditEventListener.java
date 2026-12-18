package lk.customsebid.notificationaudit.kafka;

import lk.customsebid.notificationaudit.entity.AuditAction;
import lk.customsebid.notificationaudit.entity.AuditStatus;
import lk.customsebid.notificationaudit.service.AuditService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AuditEventListener {

    // own group, so audit also gets every message the notification listeners get
    private static final String AUDIT_GROUP = "notification-audit-service-audit";

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);

    private final AuditService auditService;

    public AuditEventListener(AuditService auditService) {
        this.auditService = auditService;
    }

    // record that an auction got a winner
    @KafkaListener(
            topics = KafkaTopics.WINNER_DECLARED,
            groupId = AUDIT_GROUP,
            properties = "spring.json.value.default.type=lk.customsebid.notificationaudit.kafka.WinnerDeclaredEvent"
    )
    public void onWinnerDeclared(WinnerDeclaredEvent event) {
        log.info("Audit: WinnerDeclared for auction {}", event.auctionId());

        auditService.record(
                event.winnerId(),
                AuditAction.WINNER_DECLARED,
                "AUCTION",
                event.auctionId(),
                AuditStatus.SUCCESS,
                "winning_bid_id=" + event.winningBidId() + ", winning_amount=" + event.winningAmount());
    }
}
