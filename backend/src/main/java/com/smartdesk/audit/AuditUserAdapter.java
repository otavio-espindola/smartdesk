package com.smartdesk.audit;

import com.smartdesk.users.AuthUser;
import com.smartdesk.users.UserAuditPort;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class AuditUserAdapter implements UserAuditPort {

    private final AuditService auditService;

    public AuditUserAdapter(AuditService auditService) {
        this.auditService = auditService;
    }

    @Override
    public void log(AuthUser actor, UUID ticketId, String action, Map<String, Object> details) {
        auditService.log(actor, ticketId, action, details);
    }
}
