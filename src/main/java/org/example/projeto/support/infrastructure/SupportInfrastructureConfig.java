package org.example.projeto.support.infrastructure;

import org.example.projeto.support.application.AiClassificationClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SupportInfrastructureConfig {

    @Bean
    @ConditionalOnMissingBean(AiClassificationClient.class)
    AiClassificationClient aiClassificationClient(
            @Value("${app.support.ai.base-url:}") String baseUrl,
            @Value("${app.support.ai.api-key:}") String apiKey,
            @Value("${app.support.ai.model:support-classifier-v1}") String model
    ) {
        if (baseUrl == null || baseUrl.isBlank() || apiKey == null || apiKey.isBlank()) {
            return new StubAiClassificationClient();
        }
        return new HttpAiClassificationClient(baseUrl.trim(), apiKey.trim(), model.trim());
    }
}
