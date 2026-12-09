package com.smartdesk.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.smartdesk.ai.AiDtos.AiDecisionResponse;
import com.smartdesk.ai.AiDtos.AiSuggestionDto;
import com.smartdesk.audit.AuditService;
import com.smartdesk.common.api.ApiException;
import com.smartdesk.config.AppProperties;
import com.smartdesk.tickets.Category;
import com.smartdesk.tickets.CategoryRepository;
import com.smartdesk.tickets.MessageVisibility;
import com.smartdesk.tickets.SlaService;
import com.smartdesk.tickets.Ticket;
import com.smartdesk.tickets.TicketMessage;
import com.smartdesk.tickets.TicketMessageRepository;
import com.smartdesk.tickets.TicketPriority;
import com.smartdesk.tickets.TicketRepository;
import com.smartdesk.tickets.TicketService;
import com.smartdesk.users.AuthUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final AiProvider provider;
    private final AppProperties properties;
    private final AiSuggestionRepository suggestions;
    private final TicketRepository tickets;
    private final TicketMessageRepository messages;
    private final CategoryRepository categories;
    private final AuditService auditService;
    private final PromptService prompts;
    private final ObjectMapper objectMapper;
    private final SlaService slaService;
    private final TicketService ticketService;

    public AiService(AiProvider provider, AppProperties properties, AiSuggestionRepository suggestions,
                     TicketRepository tickets, TicketMessageRepository messages, CategoryRepository categories,
                     AuditService auditService, PromptService prompts, ObjectMapper objectMapper,
                     SlaService slaService, TicketService ticketService) {
        this.provider = provider;
        this.properties = properties;
        this.suggestions = suggestions;
        this.tickets = tickets;
        this.messages = messages;
        this.categories = categories;
        this.auditService = auditService;
        this.prompts = prompts;
        this.objectMapper = objectMapper;
        this.slaService = slaService;
        this.ticketService = ticketService;
    }

    @Transactional
    public AiSuggestionDto suggest(AuthUser me, UUID ticketId, AiSuggestionKind kind) {
        Ticket ticket = ticketService.getForStaff(me, ticketId);
        return dto(createSuggestion(me, ticket, kind));
    }

    /** Chamado após o commit da criação do chamado; nunca bloqueia a abertura. */
    @Transactional
    public void autoSuggest(UUID ticketId) {
        Ticket ticket = tickets.findById(ticketId).orElse(null);
        if (ticket == null) {
            return;
        }
        for (AiSuggestionKind kind : List.of(AiSuggestionKind.CLASSIFICACAO, AiSuggestionKind.PRIORIDADE)) {
            try {
                createSuggestion(null, ticket, kind);
            } catch (Exception ex) {
                log.warn("IA automática falhou para o chamado {} ({}): {}", ticketId, kind, ex.getMessage());
            }
        }
    }

    public List<AiSuggestionDto> listSuggestions(AuthUser me, UUID ticketId) {
        ticketService.getForStaff(me, ticketId);
        return suggestions.findByTicketIdOrderByCreatedAtDesc(ticketId).stream().map(this::dto).toList();
    }

    @Transactional
    public AiDecisionResponse accept(AuthUser me, UUID suggestionId) {
        AiSuggestion suggestion = findSuggestion(suggestionId);
        Ticket ticket = ticketService.getForStaff(me, suggestion.getTicket().getId());
        if (suggestion.getStatus() != AiSuggestionStatus.PENDENTE) {
            throw ApiException.conflict("Esta sugestão já foi avaliada");
        }

        JsonNode payload = parseJson(suggestion.getPayload());
        switch (suggestion.getKind()) {
            case CLASSIFICACAO -> {
                String categoryId = payload.path("categoryId").asText("");
                if (!categoryId.isBlank()) {
                    try {
                        categories.findById(UUID.fromString(categoryId)).ifPresent(ticket::setCategory);
                    } catch (IllegalArgumentException ignored) {
                        // payload inválido não deve derrubar o aceite
                    }
                }
                auditService.log(me, ticket.getId(), "IA_ACEITA",
                        Map.of("kind", "CLASSIFICACAO", "suggestionId", suggestion.getId().toString()));
            }
            case PRIORIDADE -> {
                TicketPriority priority = parsePriority(payload.path("priority").asText("MEDIA"));
                ticket.setPriority(priority);
                ticket.setSlaDueAt(slaService.resolveDueAt(priority, ticket.getCreatedAt()));
                auditService.log(me, ticket.getId(), "IA_ACEITA",
                        Map.of("kind", "PRIORIDADE", "suggestionId", suggestion.getId().toString(),
                                "priority", priority.name()));
            }
            default -> auditService.log(me, ticket.getId(), "IA_ACEITA",
                    Map.of("kind", suggestion.getKind().name(), "suggestionId", suggestion.getId().toString()));
        }

        suggestion.setStatus(AiSuggestionStatus.ACEITA);
        suggestion.setDecidedAt(Instant.now());
        suggestion.setDecidedBy(me.id());
        return new AiDecisionResponse(suggestion.getId(), suggestion.getStatus(), payload);
    }

    @Transactional
    public AiDecisionResponse reject(AuthUser me, UUID suggestionId) {
        AiSuggestion suggestion = findSuggestion(suggestionId);
        ticketService.getForStaff(me, suggestion.getTicket().getId());
        if (suggestion.getStatus() != AiSuggestionStatus.PENDENTE) {
            throw ApiException.conflict("Esta sugestão já foi avaliada");
        }
        suggestion.setStatus(AiSuggestionStatus.REJEITADA);
        suggestion.setDecidedAt(Instant.now());
        suggestion.setDecidedBy(me.id());
        auditService.log(me, suggestion.getTicket().getId(), "IA_REJEITADA",
                Map.of("kind", suggestion.getKind().name(), "suggestionId", suggestion.getId().toString()));
        return new AiDecisionResponse(suggestion.getId(), suggestion.getStatus(), parseJson(suggestion.getPayload()));
    }

    // ---------- geração ----------

    private AiSuggestion createSuggestion(AuthUser actor, Ticket ticket, AiSuggestionKind kind) {
        String systemPrompt = systemPrompt(kind);
        String userPrompt = userPrompt(kind, ticket);

        String raw;
        try {
            raw = provider.chat(systemPrompt, userPrompt);
        } catch (Exception ex) {
            if (kind == AiSuggestionKind.CLASSIFICACAO || kind == AiSuggestionKind.PRIORIDADE) {
                raw = heuristic(kind, ticket);
            } else {
                throw ApiException.serviceUnavailable("Serviço de IA indisponível no momento");
            }
        }

        AiSuggestion suggestion = new AiSuggestion();
        suggestion.setTicket(ticket);
        suggestion.setKind(kind);
        suggestion.setStatus(AiSuggestionStatus.PENDENTE);
        suggestion.setPayload(normalize(kind, raw, ticket));
        suggestion.setProvider(provider.name());
        suggestion.setModel("mock".equals(provider.name()) ? "mock" : properties.getAi().getModel());
        suggestions.save(suggestion);

        if (actor != null) {
            auditService.log(actor, ticket.getId(), "IA_SUGERIDA",
                    Map.of("kind", kind.name(), "suggestionId", suggestion.getId().toString()));
        }
        return suggestion;
    }

    private String systemPrompt(AiSuggestionKind kind) {
        return switch (kind) {
            case CLASSIFICACAO -> prompts.render("classify", Map.of("categories", categoryList()));
            case PRIORIDADE -> prompts.load("priority");
            case RESPOSTA -> prompts.load("reply");
            case RESUMO -> prompts.load("summary");
        };
    }

    private String categoryList() {
        return categories.findByActiveTrueOrderByNameAsc().stream()
                .map(category -> "- " + category.getName() + ": "
                        + (category.getDescription() == null ? "" : category.getDescription()))
                .collect(Collectors.joining("\n"));
    }

    private String userPrompt(AiSuggestionKind kind, Ticket ticket) {
        StringBuilder sb = new StringBuilder();
        sb.append("Chamado ").append(ticket.getProtocol()).append('\n');
        sb.append("Título: ").append(ticket.getTitle()).append('\n');
        sb.append("Categoria atual: ")
                .append(ticket.getCategory() == null ? "não definida" : ticket.getCategory().getName()).append('\n');
        sb.append("Prioridade atual: ").append(ticket.getPriority()).append('\n');
        sb.append("Estado atual: ").append(ticket.getStatus()).append("\n\n");
        sb.append("Descrição:\n").append(truncate(ticket.getDescription(), 6000)).append('\n');

        if (kind == AiSuggestionKind.RESPOSTA || kind == AiSuggestionKind.RESUMO) {
            sb.append("\nHistórico de mensagens:\n");
            for (TicketMessage message : messages.findByTicketIdOrderByCreatedAtAsc(ticket.getId())) {
                sb.append('[').append(message.getCreatedAt()).append("] ")
                        .append(message.getAuthor().getName())
                        .append(message.getVisibility() == MessageVisibility.INTERNA ? " (nota interna)" : "")
                        .append(": ").append(truncate(message.getBody(), 1200)).append('\n');
            }
        }
        if (kind == AiSuggestionKind.RESPOSTA) {
            sb.append("\nEscreva a resposta em nome de ")
                    .append(ticket.getAssignee() == null ? "um atendente do SmartDesk" : ticket.getAssignee().getName())
                    .append('.');
        }
        return truncate(sb.toString(), 12000);
    }

    private String normalize(AiSuggestionKind kind, String raw, Ticket ticket) {
        JsonNode node = parseJson(raw);
        ObjectNode out = objectMapper.createObjectNode();

        switch (kind) {
            case CLASSIFICACAO -> {
                String name = text(node, "categoryName", text(node, "category", ""));
                Category category = categories.findByNameIgnoreCase(name.trim()).orElse(null);
                out.put("categoryId", category == null ? null : category.getId().toString());
                out.put("categoryName", category == null ? name : category.getName());
                out.put("confidence", clamp(node.path("confidence").asDouble(0.5)));
                out.put("rationale", text(node, "rationale", "Sugestão gerada automaticamente"));
            }
            case PRIORIDADE -> {
                TicketPriority priority = parsePriority(text(node, "priority", "MEDIA"));
                out.put("priority", priority.name());
                out.put("confidence", clamp(node.path("confidence").asDouble(0.5)));
                out.put("rationale", text(node, "rationale", "Sugestão gerada automaticamente"));
                ArrayNode signals = out.putArray("signals");
                node.path("signals").forEach(signal -> signals.add(signal.asText()));
            }
            case RESPOSTA -> out.put("body", text(node, "body", raw == null ? "" : raw.trim()));
            case RESUMO -> {
                out.put("summary", text(node, "summary", raw == null ? "" : raw.trim()));
                out.put("currentState", text(node, "currentState", ticket.getStatus().name()));
                out.put("nextStep", text(node, "nextStep", ""));
                ArrayNode keyPoints = out.putArray("keyPoints");
                node.path("keyPoints").forEach(point -> keyPoints.add(point.asText()));
            }
        }
        return out.toString();
    }

    private String heuristic(AiSuggestionKind kind, Ticket ticket) {
        String text = (ticket.getTitle() + " " + ticket.getDescription()).toLowerCase(Locale.ROOT);
        if (kind == AiSuggestionKind.CLASSIFICACAO) {
            String category = "Suporte Geral";
            if (containsAny(text, "senha", "login", "acesso", "conta", "autentic")) {
                category = "Conta e Acesso";
            } else if (containsAny(text, "cobrança", "cobranca", "pagamento", "fatura", "plano")) {
                category = "Cobrança";
            } else if (containsAny(text, "integração", "integracao", "api", "webhook")) {
                category = "Integração";
            } else if (containsAny(text, "rede", "conexão", "conexao", "vpn", "dns", "lentidão", "lentidao")) {
                category = "Rede e Conectividade";
            } else if (containsAny(text, "equipamento", "impressora", "notebook", "monitor")) {
                category = "Hardware";
            } else if (containsAny(text, "documentação", "documentacao", "manual", "guia")) {
                category = "Documentação";
            } else if (containsAny(text, "erro", "bug", "sistema", "travando", "indisponível", "indisponivel")) {
                category = "Sistema";
            }
            return objectMapper.createObjectNode()
                    .put("categoryName", category)
                    .put("confidence", 0.4)
                    .put("rationale", "Classificação por palavras-chave (provedor de IA indisponível)")
                    .toString();
        }

        TicketPriority priority = containsAny(text, "urgente", "crítico", "critico", "parado",
                "não consigo", "nao consigo", "produção", "producao")
                ? TicketPriority.ALTA : TicketPriority.MEDIA;
        return objectMapper.createObjectNode()
                .put("priority", priority.name())
                .put("confidence", 0.35)
                .put("rationale", "Prioridade estimada por palavras-chave (provedor de IA indisponível)")
                .toString();
    }

    // ---------- utilitários ----------

    private AiSuggestion findSuggestion(UUID id) {
        return suggestions.findById(id).orElseThrow(() -> ApiException.notFound("Sugestão não encontrada"));
    }

    private AiSuggestionDto dto(AiSuggestion suggestion) {
        return new AiSuggestionDto(suggestion.getId(), suggestion.getTicket().getId(), suggestion.getKind(),
                suggestion.getStatus(), parseJson(suggestion.getPayload()), suggestion.getProvider(),
                suggestion.getModel(), suggestion.getCreatedAt(), suggestion.getDecidedAt());
    }

    private JsonNode parseJson(String raw) {
        String cleaned = raw == null ? "" : raw.trim();
        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            cleaned = cleaned.substring(start, end + 1);
        }
        try {
            return objectMapper.readTree(cleaned);
        } catch (Exception ex) {
            return objectMapper.createObjectNode();
        }
    }

    private TicketPriority parsePriority(String raw) {
        if (raw == null) {
            return TicketPriority.MEDIA;
        }
        String normalized = Normalizer.normalize(raw.trim().toUpperCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        try {
            return TicketPriority.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return TicketPriority.MEDIA;
        }
    }

    private String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asText().isBlank() ? fallback : value.asText();
    }

    private double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max) + "\n[...]";
    }

    private boolean containsAny(String text, String... terms) {
        for (String term : terms) {
            if (text.contains(term)) {
                return true;
            }
        }
        return false;
    }
}
