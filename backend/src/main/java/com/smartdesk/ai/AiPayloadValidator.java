package com.smartdesk.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartdesk.tickets.Category;
import com.smartdesk.tickets.CategoryRepository;
import com.smartdesk.tickets.TicketPriority;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AiPayloadValidator {

    private final CategoryRepository categories;

    public AiPayloadValidator(CategoryRepository categories) {
        this.categories = categories;
    }

    public boolean validate(AiSuggestionKind kind, JsonNode payload) {
        if (payload == null || payload.isNull() || !payload.isObject()) {
            return false;
        }

        return switch (kind) {
            case CLASSIFICACAO -> validateClassification(payload);
            case PRIORIDADE -> validatePriority(payload);
            case RESPOSTA -> validateReply(payload);
            case RESUMO -> validateSummary(payload);
        };
    }

    private boolean validateClassification(JsonNode payload) {
        String categoryId = text(payload, "categoryId");
        if (categoryId.isBlank()) {
            return false;
        }
        try {
            java.util.UUID id = java.util.UUID.fromString(categoryId);
            Category category = categories.findById(id).orElse(null);
            if (category == null || !category.isActive()) {
                return false;
            }
        } catch (IllegalArgumentException ex) {
            return false;
        }
        double confidence = payload.path("confidence").asDouble(-1);
        String rationale = text(payload, "rationale");
        return confidence >= 0 && confidence <= 1
                && rationale.length() <= 500;
    }

    private boolean validatePriority(JsonNode payload) {
        String value = text(payload, "priority").toUpperCase(Locale.ROOT);
        try {
            TicketPriority.valueOf(value);
        } catch (IllegalArgumentException ex) {
            return false;
        }
        double confidence = payload.path("confidence").asDouble(-1);
        return confidence >= 0 && confidence <= 1;
    }

    private boolean validateReply(JsonNode payload) {
        String body = text(payload, "body");
        return !body.isBlank() && body.length() <= 4000;
    }

    private boolean validateSummary(JsonNode payload) {
        String summary = text(payload, "summary");
        String nextStep = text(payload, "nextStep");
        if (summary.isBlank() || summary.length() > 1200 || nextStep.length() > 300) {
            return false;
        }
        JsonNode keyPoints = payload.path("keyPoints");
        if (!keyPoints.isArray() || keyPoints.size() > 10) {
            return false;
        }
        for (JsonNode point : keyPoints) {
            if (!point.isTextual() || point.asText().isBlank() || point.asText().length() > 200) {
                return false;
            }
        }
        return true;
    }

    private static String text(JsonNode payload, String field) {
        JsonNode value = payload.path(field);
        return value.isTextual() ? value.asText("") : "";
    }
}
