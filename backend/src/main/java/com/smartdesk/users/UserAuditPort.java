package com.smartdesk.users;

import java.util.Map;
import java.util.UUID;

/** Porta de auditoria usada pelo domínio de usuários. */
public interface UserAuditPort {

    void log(AuthUser actor, UUID ticketId, String action, Map<String, Object> details);
}
