package com.smartdesk.tickets;

import java.util.UUID;

public record TicketFilter(
        TicketStatus status,
        TicketPriority priority,
        UUID categoryId,
        UUID assigneeId,
        String search,
        Boolean overdue
) {
}
