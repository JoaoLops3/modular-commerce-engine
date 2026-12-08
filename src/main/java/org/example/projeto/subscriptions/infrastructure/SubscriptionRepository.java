package org.example.projeto.subscriptions.infrastructure;

import java.util.Optional;
import org.example.projeto.subscriptions.domain.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    Optional<Subscription> findByExternalSubscriptionId(String externalSubscriptionId);
}
