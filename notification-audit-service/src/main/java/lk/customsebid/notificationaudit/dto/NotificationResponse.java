package lk.customsebid.notificationaudit.dto;

import lk.customsebid.notificationaudit.entity.Notification;
import lk.customsebid.notificationaudit.entity.NotificationStatus;
import lk.customsebid.notificationaudit.entity.NotificationType;

import java.time.Instant;
import java.util.UUID;

// data we send back, so the entity is not exposed directly
public record NotificationResponse(
        UUID id,
        UUID userId,
        NotificationType type,
        String title,
        String message,
        NotificationStatus status,
        Instant createdAt,
        Instant readAt
) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getUserId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getStatus(),
                notification.getCreatedAt(),
                notification.getReadAt()
        );
    }
}
