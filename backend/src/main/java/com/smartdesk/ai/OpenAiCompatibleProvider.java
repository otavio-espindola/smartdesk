package com.smartdesk.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartdesk.config.AppProperties;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Integração com qualquer API compatível com o formato de chat da OpenAI
 * (OpenAI, Groq, OpenRouter, Ollama, LM Studio etc.).
 */
public class OpenAiCompatibleProvider implements AiProvider {

    private final RestClient restClient;
    private final String model;

    public OpenAiCompatibleProvider(AppProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMillis = (int) properties.getAi().getTimeout().toMillis();
        factory.setConnectTimeout(timeoutMillis);
        factory.setReadTimeout(timeoutMillis);
        this.restClient = RestClient.builder()
                .baseUrl(properties.getAi().getBaseUrl())
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.getAi().getApiKey())
                .requestFactory(factory)
                .build();
        this.model = properties.getAi().getModel();
    }

    @Override
    public String name() {
        return "openai-compatible";
    }

    @Override
    public String chat(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.2,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        JsonNode response = restClient.post()
                .uri("/chat/completions")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);

        String content = response == null ? ""
                : response.path("choices").path(0).path("message").path("content").asText("");
        if (content.isBlank()) {
            throw new IllegalStateException("Resposta vazia do provedor de IA");
        }
        return content;
    }
}
