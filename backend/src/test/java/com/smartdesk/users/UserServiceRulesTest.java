package com.smartdesk.users;

import com.smartdesk.audit.AuditService;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.users.UserDtos.UpdateUserRequest;
import com.smartdesk.users.UserDtos.UserUpdateResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceRulesTest {

    private final UserRepository users = mock(UserRepository.class);
    private final UserTicketReleasePort ticketRelease = mock(UserTicketReleasePort.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final AuditService audit = mock(AuditService.class);
    private final UserService service = new UserService(users, ticketRelease, passwordEncoder, audit);

    @Test
    void adminCannotDeactivateOwnAccount() {
        User admin = user(Role.ADMIN, true);
        when(users.findById(admin.getId())).thenReturn(Optional.of(admin));

        ApiException ex = assertThrows(ApiException.class, () -> service.update(
                AuthUser.from(admin), admin.getId(), new UpdateUserRequest("Admin", Role.ADMIN, false)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void adminCannotDemoteOwnAccount() {
        User admin = user(Role.ADMIN, true);
        when(users.findById(admin.getId())).thenReturn(Optional.of(admin));

        ApiException ex = assertThrows(ApiException.class, () -> service.update(
                AuthUser.from(admin), admin.getId(), new UpdateUserRequest("Admin", Role.ATENDENTE, true)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void cannotDeactivateLastActiveAdmin() {
        User admin = user(Role.ADMIN, true);
        User otherAdmin = user(Role.ADMIN, true);
        when(users.findById(admin.getId())).thenReturn(Optional.of(admin));
        when(users.countByRoleAndActiveTrue(Role.ADMIN)).thenReturn(1L);

        ApiException ex = assertThrows(ApiException.class, () -> service.update(
                AuthUser.from(otherAdmin), admin.getId(), new UpdateUserRequest("Admin", Role.ADMIN, false)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
        verify(ticketRelease, never()).releaseOpenTickets(any(), any(), any(), any());
    }

    @Test
    void deactivatingAgentReleasesOpenTickets() {
        User agent = user(Role.ATENDENTE, true);
        when(users.findById(agent.getId())).thenReturn(Optional.of(agent));
        when(ticketRelease.releaseOpenTickets(eq(agent.getId()), any(),
                any(AuthUser.class), eq("usuário desativado"))).thenReturn(2);

        UserUpdateResponse response = service.update(
                AuthUser.from(user(Role.ADMIN, true)), agent.getId(),
                new UpdateUserRequest("Agente", Role.ATENDENTE, false));

        assertEquals(2, response.releasedTickets());
    }

    @Test
    void demotingAgentToCustomerReleasesOpenTickets() {
        User agent = user(Role.ATENDENTE, true);
        when(users.findById(agent.getId())).thenReturn(Optional.of(agent));
        when(ticketRelease.releaseOpenTickets(eq(agent.getId()), any(),
                any(AuthUser.class), eq("perfil alterado"))).thenReturn(1);

        UserUpdateResponse response = service.update(
                AuthUser.from(user(Role.ADMIN, true)), agent.getId(),
                new UpdateUserRequest("Agente", Role.CLIENTE, true));

        assertEquals(1, response.releasedTickets());
        assertEquals(Role.CLIENTE, agent.getRole());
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
