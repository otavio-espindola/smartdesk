package com.smartdesk.ai;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

public final class AiDtos {

    private AiDtos() {
    }

    public record AiSuggestionDto(
            UUID id,
            UUID ticketId,
            AiSuggestionKind kind,
            AiSuggestionStatus status,
            JsonNode payload,
            String provider,
            String model,
            Instant createdAt,
            Instant decidedAt
    ) {
    }

    public record AiDecisionResponse(UUID id, AiSuggestionStatus status, JsonNode payload) {
    }
}
