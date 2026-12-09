package com.smartdesk.audit;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartdesk.audit.AuditDtos.AuditEntryDto;
import com.smartdesk.audit.AuditDtos.TicketEventDto;
import com.smartdesk.common.api.PageResponse;
import com.smartdesk.users.AuthUser;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class AuditService {

    /** Eventos que o cliente pode ver no próprio chamado. */
    private static final Set<String> CUSTOMER_VISIBLE = Set.of(
            "TICKET_CRIADO",
            "TICKET_STATUS_ALTERADO"
    );

    private final AuditLogRepository repository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void log(AuthUser actor, UUID ticketId, String action, Map<String, Object> details) {
        log(actor.id(), actor.name(), ticketId, action, details);
    }

    @Transactional
    public void logSystem(UUID ticketId, String action, Map<String, Object> details) {
        log(null, "Sistema", ticketId, action, details);
    }

    @Transactional
    public void log(UUID actorId, String actorName, UUID ticketId, String action, Map<String, Object> details) {
        AuditLog entry = new AuditLog();
        entry.setActorId(actorId);
        entry.setActorName(actorName);
        entry.setTicketId(ticketId);
        entry.setAction(action);
        entry.setDetails(write(details));
        repository.save(entry);
    }

    public List<TicketEventDto> ticketEvents(UUID ticketId, boolean staff) {
        return repository.findByTicketIdOrderByCreatedAtAsc(ticketId).stream()
                .filter(entry -> staff || CUSTOMER_VISIBLE.contains(entry.getAction()))
                .map(entry -> new TicketEventDto(entry.getId(), entry.getAction(), entry.getActorName(),
                        entry.getCreatedAt(), read(entry.getDetails())))
                .toList();
    }

    public PageResponse<AuditEntryDto> search(String action, UUID ticketId, UUID actorId, Pageable pageable) {
        org.springframework.data.jpa.domain.Specification<AuditLog> spec = (root, query, cb) -> cb.conjunction();
        if (action != null && !action.isBlank()) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("action"), action.trim()));
        }
        if (ticketId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("ticketId"), ticketId));
        }
        if (actorId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("actorId"), actorId));
        }
        return PageResponse.from(repository.findAll(spec, pageable),
                entry -> new AuditEntryDto(entry.getId(), entry.getAction(), entry.getActorId(),
                        entry.getActorName(), entry.getTicketId(), read(entry.getDetails()), entry.getCreatedAt()));
    }

    private String write(Map<String, Object> details) {
        try {
            return objectMapper.writeValueAsString(details == null ? Map.of() : details);
        } catch (Exception ex) {
            return "{}";
        }
    }

    private Map<String, Object> read(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
