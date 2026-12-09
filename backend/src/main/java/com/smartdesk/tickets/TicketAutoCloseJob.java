package com.smartdesk.tickets;

import com.smartdesk.audit.AuditService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Component
public class TicketAutoCloseJob {

    private static final Duration RESOLVED_TO_CLOSED = Duration.ofDays(7);

    private final TicketRepository tickets;
    private final AuditService auditService;
    private final TicketStatusMachine statusMachine;

    public TicketAutoCloseJob(TicketRepository tickets, AuditService auditService, TicketStatusMachine statusMachine) {
        this.tickets = tickets;
        this.auditService = auditService;
        this.statusMachine = statusMachine;
    }

    @Scheduled(cron = "0 15 3 * * *")
    @Transactional
    public void closeResolvedTickets() {
        Instant limit = Instant.now().minus(RESOLVED_TO_CLOSED);
        for (Ticket ticket : tickets.findResolvedBefore(TicketStatus.RESOLVIDO, limit)) {
            statusMachine.validate(ticket.getStatus(), TicketStatus.FECHADO);
            ticket.setStatus(TicketStatus.FECHADO);
            ticket.setClosedAt(Instant.now());
            auditService.logSystem(ticket.getId(), "TICKET_STATUS_ALTERADO",
                    Map.of("from", "RESOLVIDO", "to", "FECHADO", "reason", "Fechamento automático após 7 dias"));
        }
    }
}
