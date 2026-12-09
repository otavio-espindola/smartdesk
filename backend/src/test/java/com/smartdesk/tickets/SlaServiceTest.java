package com.smartdesk.tickets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlaServiceTest {

    @Mock
    private SlaPolicyRepository policies;

    @InjectMocks
    private SlaService service;

    @Test
    void usesConfiguredPolicyHours() {
        SlaPolicy policy = new SlaPolicy();
        policy.setPriority(TicketPriority.ALTA);
        policy.setResolutionHours(8);
        when(policies.findByPriorityAndActiveTrue(TicketPriority.ALTA)).thenReturn(Optional.of(policy));

        Instant from = Instant.parse("2026-01-01T10:00:00Z");

        assertEquals(from.plus(Duration.ofHours(8)), service.resolveDueAt(TicketPriority.ALTA, from));
    }

    @Test
    void fallsBackToDefaultWhenPolicyMissing() {
        when(policies.findByPriorityAndActiveTrue(TicketPriority.CRITICA)).thenReturn(Optional.empty());

        Instant from = Instant.parse("2026-01-01T10:00:00Z");

        assertEquals(from.plus(Duration.ofHours(4)), service.resolveDueAt(TicketPriority.CRITICA, from));
    }
}
