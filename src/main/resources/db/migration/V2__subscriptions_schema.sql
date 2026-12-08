-- Schema do domínio subscriptions (planos locais, assinaturas e idempotência de webhooks).

CREATE TABLE subscription_plans (
    id                  BIGSERIAL PRIMARY KEY,
    external_price_id   VARCHAR(128) NOT NULL,
    name                VARCHAR(255) NOT NULL,
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_subscription_plans_external_price_id UNIQUE (external_price_id)
);

CREATE TABLE subscriptions (
    id                          BIGSERIAL PRIMARY KEY,
    external_subscription_id    VARCHAR(128) NOT NULL,
    plan_id                     BIGINT       NOT NULL,
    status                      VARCHAR(32)  NOT NULL,
    current_period_end          TIMESTAMPTZ,
    provider_version            BIGINT       NOT NULL DEFAULT 0,
    created_at                  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_subscriptions_external_id UNIQUE (external_subscription_id),
    CONSTRAINT fk_subscriptions_plan
        FOREIGN KEY (plan_id) REFERENCES subscription_plans (id),
    CONSTRAINT ck_subscriptions_status
        CHECK (status IN ('ACTIVE', 'PAST_DUE', 'CANCELED'))
);

CREATE INDEX idx_subscriptions_plan_id ON subscriptions (plan_id);
CREATE INDEX idx_subscriptions_status ON subscriptions (status);

CREATE TABLE processed_events (
    event_id        VARCHAR(255) NOT NULL,
    event_type      VARCHAR(128) NOT NULL,
    processed_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_processed_events PRIMARY KEY (event_id)
);
