package org.example.projeto.subscriptions.infrastructure;

import org.example.projeto.subscriptions.application.SubscriptionProviderClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SubscriptionsInfrastructureConfig {

    @Bean
    @ConditionalOnMissingBean(SubscriptionProviderClient.class)
    StubSubscriptionProviderClient stubSubscriptionProviderClient() {
        return new StubSubscriptionProviderClient();
    }
}
