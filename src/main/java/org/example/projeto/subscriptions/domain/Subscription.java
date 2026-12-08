package org.example.projeto.subscriptions.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_subscription_id", nullable = false, unique = true, length = 128)
    private String externalSubscriptionId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SubscriptionStatus status;

    @Column(name = "current_period_end")
    private Instant currentPeriodEnd;

    /**
     * Versão/timestamp do provedor usada para observabilidade e comparação;
     * a fonte da verdade na reconciliação é sempre o estado atual do provedor.
     */
    @Column(name = "provider_version", nullable = false)
    private long providerVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Subscription() {
    }

    public Subscription(
            String externalSubscriptionId,
            SubscriptionPlan plan,
            SubscriptionStatus status,
            Instant currentPeriodEnd,
            long providerVersion
    ) {
        this.externalSubscriptionId = externalSubscriptionId;
        this.plan = plan;
        this.status = status;
        this.currentPeriodEnd = currentPeriodEnd;
        this.providerVersion = providerVersion;
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public Long getId() {
        return id;
    }

    public String getExternalSubscriptionId() {
        return externalSubscriptionId;
    }

    public SubscriptionPlan getPlan() {
        return plan;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public Instant getCurrentPeriodEnd() {
        return currentPeriodEnd;
    }

    public long getProviderVersion() {
        return providerVersion;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /**
     * Aplica o estado reconciliado do provedor.
     * Eventos atrasados não “vencinam” o tempo: quem manda é o snapshot atual.
     */
    public void reconcileFromProvider(
            SubscriptionPlan plan,
            SubscriptionStatus status,
            Instant currentPeriodEnd,
            long providerVersion
    ) {
        this.plan = plan;
        this.status = status;
        this.currentPeriodEnd = currentPeriodEnd;
        this.providerVersion = providerVersion;
        this.updatedAt = Instant.now();
    }
}
