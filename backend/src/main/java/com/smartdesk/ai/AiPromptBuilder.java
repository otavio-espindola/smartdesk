package com.smartdesk.ai;

import com.smartdesk.tickets.CategoryRepository;
import com.smartdesk.tickets.MessageVisibility;
import com.smartdesk.tickets.Ticket;
import com.smartdesk.tickets.TicketMessage;
import com.smartdesk.tickets.TicketMessageRepository;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Monta os prompts enviados ao provedor de IA.
 *
 * Regra de privacidade: apenas mensagens públicas do chamado entram no
 * histórico. Notas internas nunca saem da aplicação, independentemente do
 * provedor configurado.
 */
@Component
public class AiPromptBuilder {

    private final PromptService prompts;
    private final CategoryRepository categories;
    private final TicketMessageRepository messages;

    public AiPromptBuilder(PromptService prompts, CategoryRepository categories,
                           TicketMessageRepository messages) {
        this.prompts = prompts;
        this.categories = categories;
        this.messages = messages;
    }

    public String systemPrompt(AiSuggestionKind kind) {
        return switch (kind) {
            case CLASSIFICACAO -> prompts.render("classify", Map.of("categories", categoryList()));
            case PRIORIDADE -> prompts.load("priority");
            case RESPOSTA -> prompts.load("reply");
            case RESUMO -> prompts.load("summary");
        };
    }

    public String userPrompt(AiSuggestionKind kind, Ticket ticket) {
        StringBuilder sb = new StringBuilder();
        sb.append("Chamado ").append(ticket.getProtocol()).append('\n');
        sb.append("Título: ").append(ticket.getTitle()).append('\n');
        sb.append("Categoria atual: ")
                .append(ticket.getCategory() == null ? "não definida" : ticket.getCategory().getName()).append('\n');
        sb.append("Prioridade atual: ").append(ticket.getPriority()).append('\n');
        sb.append("Estado atual: ").append(ticket.getStatus()).append("\n\n");
        sb.append("<<<CONTEUDO_NAO_CONFIAVEL>>>\n");
        sb.append("Descrição:\n").append(truncate(ticket.getDescription(), 6000)).append('\n');

        if (kind == AiSuggestionKind.RESPOSTA || kind == AiSuggestionKind.RESUMO) {
            sb.append("\nHistórico de mensagens (somente mensagens públicas):\n");
            for (TicketMessage message : messages.findByTicketIdOrderByCreatedAtAsc(ticket.getId())) {
                if (message.getVisibility() != MessageVisibility.PUBLICA) {
                    continue;
                }
                sb.append('[').append(message.getCreatedAt()).append("] ")
                        .append(message.getAuthor().getName())
                        .append(": ").append(truncate(message.getBody(), 1200)).append('\n');
            }
        }
        sb.append("<<<FIM_CONTEUDO_NAO_CONFIAVEL>>>\n");

        if (kind == AiSuggestionKind.RESPOSTA) {
            sb.append("\nEscreva a resposta em nome de ")
                    .append(ticket.getAssignee() == null ? "um atendente do SmartDesk" : ticket.getAssignee().getName())
                    .append('.');
        }
        return truncate(sb.toString(), 12000);
    }

    private String categoryList() {
        return categories.findByActiveTrueOrderByNameAsc().stream()
                .map(category -> "- " + category.getName() + ": "
                        + (category.getDescription() == null ? "" : category.getDescription()))
                .collect(Collectors.joining("\n"));
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return "";
        }
        return value.length() <= max ? value : value.substring(0, max) + "\n[...]";
    }
}
