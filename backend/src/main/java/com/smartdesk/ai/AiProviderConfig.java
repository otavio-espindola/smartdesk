package com.smartdesk.ai;

import com.smartdesk.config.AppProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiProviderConfig {

    @Bean
    AiProvider aiProvider(AppProperties properties) {
        if ("mock".equalsIgnoreCase(properties.getAi().getProvider())) {
            return new MockAiProvider();
        }
        if (properties.getAi().getApiKey() == null || properties.getAi().getApiKey().isBlank()) {
            throw new IllegalStateException(
                    "AI_API_KEY é obrigatória quando AI_PROVIDER não é 'mock'");
        }
        return new OpenAiCompatibleProvider(properties);
    }
}
