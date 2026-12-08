package org.example.projeto.subscriptions.infrastructure;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.example.projeto.subscriptions.application.ProviderSubscription;
import org.example.projeto.subscriptions.application.SubscriptionProviderClient;

/**
 * Adapter local sem rede: útil em runtime sem integração Stripe.
 * Registrado só se não houver outro {@link SubscriptionProviderClient}.
 */
public class StubSubscriptionProviderClient implements SubscriptionProviderClient {

    private final ConcurrentMap<String, ProviderSubscription> store = new ConcurrentHashMap<>();

    @Override
    public Optional<ProviderSubscription> fetchCurrentSubscription(String externalSubscriptionId) {
        return Optional.ofNullable(store.get(externalSubscriptionId));
    }

    public void put(ProviderSubscription subscription) {
        store.put(subscription.externalSubscriptionId(), subscription);
    }

    public void remove(String externalSubscriptionId) {
        store.remove(externalSubscriptionId);
    }

    public void clear() {
        store.clear();
    }
}
