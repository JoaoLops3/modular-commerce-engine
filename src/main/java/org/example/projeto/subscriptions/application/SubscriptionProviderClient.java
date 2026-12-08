package org.example.projeto.subscriptions.application;

import java.util.Optional;

/**
 * Porta para consultar o estado atual da assinatura no provedor.
 * Implementação injetável/mockável — testes não dependem de rede externa.
 */
public interface SubscriptionProviderClient {

    Optional<ProviderSubscription> fetchCurrentSubscription(String externalSubscriptionId);
}
