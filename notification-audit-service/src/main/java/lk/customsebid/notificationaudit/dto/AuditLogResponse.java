package lk.customsebid.notificationaudit.dto;

import lk.customsebid.notificationaudit.entity.AuditAction;
import lk.customsebid.notificationaudit.entity.AuditLog;
import lk.customsebid.notificationaudit.entity.AuditStatus;

import java.time.Instant;
import java.util.UUID;

// audit data we send back, so the entity is not exposed directly
public record AuditLogResponse(
        UUID id,
        UUID userId,
        AuditAction action,
        String entityType,
        UUID entityId,
        Instant timestamp,
        AuditStatus status,
        String metadata
) {

    public static AuditLogResponse from(AuditLog auditLog) {
        return new AuditLogResponse(
                auditLog.getId(),
                auditLog.getUserId(),
                auditLog.getAction(),
                auditLog.getEntityType(),
                auditLog.getEntityId(),
                auditLog.getTimestamp(),
                auditLog.getStatus(),
                auditLog.getMetadata()
        );
    }
}
