package com.smartdesk.tickets;

import com.smartdesk.audit.AuditService;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.common.storage.AttachmentTypeDetector;
import com.smartdesk.common.storage.StorageService;
import com.smartdesk.tickets.TicketDtos.AssignTicketRequest;
import com.smartdesk.users.AuthUser;
import com.smartdesk.users.Role;
import com.smartdesk.users.User;
import com.smartdesk.users.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TicketAssignmentRulesTest {

    private final TicketRepository tickets = mock(TicketRepository.class);
    private final UserService users = mock(UserService.class);
    private final TicketService service = new TicketService(
            tickets,
            mock(TicketMessageRepository.class),
            mock(AttachmentRepository.class),
            mock(CategoryRepository.class),
            mock(SlaService.class),
            mock(TicketStatusMachine.class),
            mock(ProtocolService.class),
            mock(AuditService.class),
            users,
            mock(StorageService.class),
            mock(AttachmentTypeDetector.class),
            mock(ApplicationEventPublisher.class));

    @Test
    void cannotAssignTicketToInactiveAgent() {
        User admin = user(Role.ADMIN, true);
        User inactive = user(Role.ATENDENTE, false);
        Ticket ticket = ticket();

        when(users.get(admin.getId())).thenReturn(admin);
        when(users.get(inactive.getId())).thenReturn(inactive);
        when(tickets.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        ApiException ex = assertThrows(ApiException.class, () -> service.assign(
                AuthUser.from(admin), ticket.getId(), new AssignTicketRequest(inactive.getId())));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void cannotAssignTicketToCustomer() {
        User admin = user(Role.ADMIN, true);
        User customer = user(Role.CLIENTE, true);
        Ticket ticket = ticket();

        when(users.get(admin.getId())).thenReturn(admin);
        when(users.get(customer.getId())).thenReturn(customer);
        when(tickets.findById(ticket.getId())).thenReturn(Optional.of(ticket));

        ApiException ex = assertThrows(ApiException.class, () -> service.assign(
                AuthUser.from(admin), ticket.getId(), new AssignTicketRequest(customer.getId())));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    private static Ticket ticket() {
        Ticket ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setStatus(TicketStatus.ABERTO);
        ticket.setPriority(TicketPriority.MEDIA);
        return ticket;
    }

    private static User user(Role role, boolean active) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName(role.name());
        user.setEmail(role.name().toLowerCase() + "@teste.dev");
        user.setPasswordHash("hash");
        user.setRole(role);
        user.setActive(active);
        return user;
    }
}
