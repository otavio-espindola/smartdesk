package com.smartdesk.tickets;

import java.util.UUID;

public record TicketCreatedEvent(UUID ticketId) {
}
