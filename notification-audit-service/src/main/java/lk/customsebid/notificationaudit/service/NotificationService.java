package lk.customsebid.notificationaudit.service;

import lk.customsebid.notificationaudit.dto.NotificationResponse;
import lk.customsebid.notificationaudit.entity.Notification;
import lk.customsebid.notificationaudit.entity.NotificationStatus;
import lk.customsebid.notificationaudit.entity.NotificationType;
import lk.customsebid.notificationaudit.exception.NotificationNotFoundException;
import lk.customsebid.notificationaudit.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    // new notifications always start as UNREAD
    @Transactional
    public NotificationResponse createNotification(UUID userId, NotificationType type, String title, String message) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setStatus(NotificationStatus.UNREAD);

        Notification saved = notificationRepository.save(notification);
        return NotificationResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsForUser(UUID userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional
    public NotificationResponse markAsRead(UUID id, UUID userId) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found: " + id));

        // a user can only read their own notifications
        if (!notification.getUserId().equals(userId)) {
            throw new NotificationNotFoundException("Notification not found: " + id);
        }

        // already read, keep the first read time
        if (notification.getStatus() == NotificationStatus.READ) {
            return NotificationResponse.from(notification);
        }

        notification.setStatus(NotificationStatus.READ);
        notification.setReadAt(Instant.now());
        return NotificationResponse.from(notificationRepository.save(notification));
    }
}
