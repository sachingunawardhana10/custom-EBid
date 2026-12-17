package lk.customsebid.notificationaudit.controller;

import lk.customsebid.notificationaudit.dto.NotificationResponse;
import lk.customsebid.notificationaudit.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    // id of the logged in user, sent by the gateway
    private static final String USER_ID_HEADER = "X-User-Id";

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // GET /api/notifications -> notifications of the logged in user only
    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
        return ResponseEntity.ok(notificationService.getNotificationsForUser(userId));
    }

    // PATCH /api/notifications/{id}/read -> mark one notification as read
    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @PathVariable UUID id,
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
        return ResponseEntity.ok(notificationService.markAsRead(id, userId));
    }
}
