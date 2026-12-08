package org.example.projeto.subscriptions.infrastructure;

import java.util.Optional;
import org.example.projeto.subscriptions.domain.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, Long> {

    Optional<SubscriptionPlan> findByExternalPriceId(String externalPriceId);
}
