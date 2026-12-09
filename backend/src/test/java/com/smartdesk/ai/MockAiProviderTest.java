package com.smartdesk.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MockAiProviderTest {

    private final MockAiProvider provider = new MockAiProvider();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void classifiesAccessProblem() throws Exception {
        JsonNode node = mapper.readTree(provider.chat("TASK=CLASSIFY",
                "Título: não consigo acessar minha conta\nDescrição: a senha é recusada no login"));
        assertEquals("Conta e Acesso", node.path("categoryName").asText());
    }

    @Test
    void marksOutageAsCritical() throws Exception {
        JsonNode node = mapper.readTree(provider.chat("TASK=PRIORITY",
                "Título: sistema parado\nDescrição: produção fora do ar para todos os usuários"));
        assertEquals("CRITICA", node.path("priority").asText());
    }

    @Test
    void replyAndSummaryAreValidJson() throws Exception {
        JsonNode reply = mapper.readTree(provider.chat("TASK=REPLY", "Título: erro ao salvar"));
        assertEquals(true, reply.hasNonNull("body"));

        JsonNode summary = mapper.readTree(provider.chat("TASK=SUMMARY", "Título: erro ao salvar"));
        assertEquals(true, summary.hasNonNull("summary"));
    }
}
