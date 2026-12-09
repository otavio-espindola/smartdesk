package com.smartdesk.tickets;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class SlaService {

    private final SlaPolicyRepository policies;

    public SlaService(SlaPolicyRepository policies) {
        this.policies = policies;
    }

    public Instant resolveDueAt(TicketPriority priority, Instant from) {
        int hours = policies.findByPriorityAndActiveTrue(priority)
                .map(SlaPolicy::getResolutionHours)
                .orElse(defaultHours(priority));
        return from.plus(Duration.ofHours(hours));
    }

    private int defaultHours(TicketPriority priority) {
        return switch (priority) {
            case CRITICA -> 4;
            case ALTA -> 8;
            case MEDIA -> 24;
            case BAIXA -> 72;
        };
    }
}
