package lk.customsebid.notificationaudit.repository;

import lk.customsebid.notificationaudit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    // all audit records, newest first
    List<AuditLog> findAllByOrderByTimestampDesc();
}
