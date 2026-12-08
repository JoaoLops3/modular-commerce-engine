package org.example.projeto.subscriptions.application;

import java.time.Instant;
import org.example.projeto.subscriptions.domain.SubscriptionStatus;

/**
 * Snapshot atual da assinatura no provedor (fonte da verdade na reconciliação).
 */
public record ProviderSubscription(
        String externalSubscriptionId,
        String externalPriceId,
        String planName,
        SubscriptionStatus status,
        Instant currentPeriodEnd,
        long version
) {
}
