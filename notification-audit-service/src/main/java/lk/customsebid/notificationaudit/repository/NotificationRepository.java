package lk.customsebid.notificationaudit.repository;

import lk.customsebid.notificationaudit.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    // all notifications of one user, newest first
    List<Notification> findByUserIdOrderByCreatedAtDesc(UUID userId);
}
