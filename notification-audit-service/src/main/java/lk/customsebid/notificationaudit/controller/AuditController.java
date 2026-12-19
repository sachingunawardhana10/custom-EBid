package lk.customsebid.notificationaudit.controller;

import lk.customsebid.notificationaudit.dto.AuditLogResponse;
import lk.customsebid.notificationaudit.exception.AuditAccessDeniedException;
import lk.customsebid.notificationaudit.service.AuditService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    // role of the logged in user, sent by the api gateway
    private static final String USER_ROLE_HEADER = "X-User-Role";

    private static final String ADMIN_ROLE = "ADMIN";

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    // only admins can see the audit records
    @GetMapping
    public ResponseEntity<List<AuditLogResponse>> getAuditLogs(
            @RequestHeader(USER_ROLE_HEADER) String role
    ) {
        if (!ADMIN_ROLE.equalsIgnoreCase(role)) {
            throw new AuditAccessDeniedException("Only admins can view audit records");
        }
        return ResponseEntity.ok(auditService.getAllAuditLogs());
    }
}
