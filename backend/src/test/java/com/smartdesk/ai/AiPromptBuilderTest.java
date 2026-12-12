package com.smartdesk.ai;

import com.smartdesk.tickets.CategoryRepository;
import com.smartdesk.tickets.MessageVisibility;
import com.smartdesk.tickets.Ticket;
import com.smartdesk.tickets.TicketMessage;
import com.smartdesk.tickets.TicketMessageRepository;
import com.smartdesk.tickets.TicketPriority;
import com.smartdesk.tickets.TicketStatus;
import com.smartdesk.users.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiPromptBuilderTest {

    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final TicketMessageRepository messages = mock(TicketMessageRepository.class);
    private final AiPromptBuilder builder = new AiPromptBuilder(new PromptService(), categories, messages);

    @Test
    void neverIncludesInternalNotesInPrompt() {
        Ticket ticket = ticket();
        when(messages.findByTicketIdOrderByCreatedAtAsc(ticket.getId()))
                .thenReturn(List.of(
                        message("PROBLEMA_PUBLICO", MessageVisibility.PUBLICA),
                        message("SEGREDO_INTERNO", MessageVisibility.INTERNA)));

        String prompt = builder.userPrompt(AiSuggestionKind.RESPOSTA, ticket);

        assertTrue(prompt.contains("PROBLEMA_PUBLICO"));
        assertFalse(prompt.contains("SEGREDO_INTERNO"), "nota interna não pode sair da aplicação");
        assertFalse(prompt.contains("(nota interna)"));
    }

    @Test
    void summaryAlsoUsesOnlyPublicMessages() {
        Ticket ticket = ticket();
        when(messages.findByTicketIdOrderByCreatedAtAsc(ticket.getId()))
                .thenReturn(List.of(
                        message("DETALHE_PUBLICO", MessageVisibility.PUBLICA),
                        message("COMENTARIO_INTERNO", MessageVisibility.INTERNA)));

        String prompt = builder.userPrompt(AiSuggestionKind.RESUMO, ticket);

        assertTrue(prompt.contains("DETALHE_PUBLICO"));
        assertFalse(prompt.contains("COMENTARIO_INTERNO"));
    }

    @Test
    void wrapsUntrustedContentInDelimiters() {
        Ticket ticket = ticket();
        when(messages.findByTicketIdOrderByCreatedAtAsc(ticket.getId())).thenReturn(List.of());

        String prompt = builder.userPrompt(AiSuggestionKind.RESUMO, ticket);

        assertTrue(prompt.contains("<<<CONTEUDO_NAO_CONFIAVEL>>>"));
        assertTrue(prompt.contains("<<<FIM_CONTEUDO_NAO_CONFIAVEL>>>"));
    }

    private static Ticket ticket() {
        Ticket ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setProtocol("SD-TESTE");
        ticket.setTitle("Problema de acesso");
        ticket.setDescription("Descrição do chamado");
        ticket.setPriority(TicketPriority.MEDIA);
        ticket.setStatus(TicketStatus.ABERTO);
        return ticket;
    }

    private static TicketMessage message(String body, MessageVisibility visibility) {
        User author = new User();
        author.setName(visibility == MessageVisibility.INTERNA ? "Atendente" : "Cliente");
        TicketMessage message = new TicketMessage();
        message.setAuthor(author);
        message.setBody(body);
        message.setVisibility(visibility);
        message.setCreatedAt(Instant.parse("2026-01-01T10:00:00Z"));
        return message;
    }
}
