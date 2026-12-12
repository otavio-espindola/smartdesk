package com.smartdesk.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartdesk.tickets.Category;
import com.smartdesk.tickets.CategoryRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AiPayloadValidatorTest {

    private final CategoryRepository categories = mock(CategoryRepository.class);
    private final AiPayloadValidator validator = new AiPayloadValidator(categories);
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void rejectsPriorityOutsideEnum() throws Exception {
        assertFalse(validator.validate(AiSuggestionKind.PRIORIDADE,
                mapper.readTree("{\"priority\":\"URGENTISSIMA\",\"confidence\":0.8}")));
    }

    @Test
    void acceptsValidPriority() throws Exception {
        assertTrue(validator.validate(AiSuggestionKind.PRIORIDADE,
                mapper.readTree("{\"priority\":\"ALTA\",\"confidence\":0.8}")));
    }

    @Test
    void rejectsReplyWithoutBody() throws Exception {
        assertFalse(validator.validate(AiSuggestionKind.RESPOSTA,
                mapper.readTree("{\"body\":\"   \"}")));
    }

    @Test
    void rejectsSummaryWithMissingKeyPoints() throws Exception {
        assertFalse(validator.validate(AiSuggestionKind.RESUMO,
                mapper.readTree("{\"summary\":\"Resumo válido\",\"nextStep\":\"Retomar\"}")));
    }

    @Test
    void rejectsClassificationWithInactiveCategory() throws Exception {
        UUID id = UUID.randomUUID();
        Category category = new Category();
        category.setId(id);
        category.setActive(false);
        when(categories.findById(id)).thenReturn(Optional.of(category));

        assertFalse(validator.validate(AiSuggestionKind.CLASSIFICACAO,
                mapper.readTree("{\"categoryId\":\"" + id + "\",\"confidence\":0.7,\"rationale\":\"ok\"}")));
    }
}
