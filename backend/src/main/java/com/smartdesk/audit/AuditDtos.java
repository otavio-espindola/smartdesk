package com.smartdesk.audit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class AuditDtos {

    private AuditDtos() {
    }

    public record AuditEntryDto(
            UUID id,
            String action,
            UUID actorId,
            String actorName,
            UUID ticketId,
            Map<String, Object> details,
            Instant createdAt
    ) {
    }

    public record TicketEventDto(
            UUID id,
            String action,
            String actorName,
            Instant createdAt,
            Map<String, Object> details
    ) {
    }
}
