package lk.customsebid.notificationaudit.service;

import lk.customsebid.notificationaudit.dto.AuditLogResponse;
import lk.customsebid.notificationaudit.entity.AuditAction;
import lk.customsebid.notificationaudit.entity.AuditLog;
import lk.customsebid.notificationaudit.entity.AuditStatus;
import lk.customsebid.notificationaudit.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    // saves one audit record
    @Transactional
    public AuditLog record(
            UUID userId,
            AuditAction action,
            String entityType,
            UUID entityId,
            AuditStatus status,
            String metadata
    ) {
        AuditLog auditLog = new AuditLog();
        auditLog.setUserId(userId);
        auditLog.setAction(action);
        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setStatus(status);
        auditLog.setMetadata(metadata);
        return auditLogRepository.save(auditLog);
    }

    // all audit records, newest first
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAllAuditLogs() {
        return auditLogRepository.findAllByOrderByTimestampDesc()
                .stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}
