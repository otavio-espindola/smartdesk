package com.smartdesk.tickets;

import com.smartdesk.audit.AuditService;
import com.smartdesk.users.AuthUser;
import com.smartdesk.users.UserTicketReleasePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class TicketUserCleanupService implements UserTicketReleasePort {

    private static final Set<TicketStatus> OPEN_STATUSES = EnumSet.of(
            TicketStatus.ABERTO,
            TicketStatus.EM_ATENDIMENTO,
            TicketStatus.AGUARDANDO_CLIENTE
    );

    private final TicketRepository tickets;
    private final AuditService auditService;

    public TicketUserCleanupService(TicketRepository tickets, AuditService auditService) {
        this.tickets = tickets;
        this.auditService = auditService;
    }

    @Override
    public int releaseOpenTickets(UUID userId, String userName, AuthUser actor, String reason) {
        List<Ticket> assigned = tickets.findByAssigneeIdAndStatusIn(userId, OPEN_STATUSES);
        for (Ticket ticket : assigned) {
            ticket.setAssignee(null);
            auditService.log(actor, ticket.getId(), "TICKET_LIBERADO",
                    Map.of("from", userName, "reason", reason));
        }
        return assigned.size();
    }
}
