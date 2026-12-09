package com.smartdesk.ai;

import com.smartdesk.ai.AiDtos.AiDecisionResponse;
import com.smartdesk.ai.AiDtos.AiSuggestionDto;
import com.smartdesk.users.AuthUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/tickets/{id}/ai/classify")
    public AiSuggestionDto classify(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return aiService.suggest(me, id, AiSuggestionKind.CLASSIFICACAO);
    }

    @PostMapping("/tickets/{id}/ai/priority")
    public AiSuggestionDto priority(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return aiService.suggest(me, id, AiSuggestionKind.PRIORIDADE);
    }

    @PostMapping("/tickets/{id}/ai/reply")
    public AiSuggestionDto reply(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return aiService.suggest(me, id, AiSuggestionKind.RESPOSTA);
    }

    @PostMapping("/tickets/{id}/ai/summary")
    public AiSuggestionDto summary(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return aiService.suggest(me, id, AiSuggestionKind.RESUMO);
    }

    @GetMapping("/tickets/{id}/ai/suggestions")
    public List<AiSuggestionDto> suggestions(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id) {
        return aiService.listSuggestions(me, id);
    }

    @PostMapping("/ai/suggestions/{suggestionId}/accept")
    public AiDecisionResponse accept(@AuthenticationPrincipal AuthUser me, @PathVariable UUID suggestionId) {
        return aiService.accept(me, suggestionId);
    }

    @PostMapping("/ai/suggestions/{suggestionId}/reject")
    public AiDecisionResponse reject(@AuthenticationPrincipal AuthUser me, @PathVariable UUID suggestionId) {
        return aiService.reject(me, suggestionId);
    }
}
