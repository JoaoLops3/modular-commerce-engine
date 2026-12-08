-- Schema do domínio support (mensagens de atendimento + classificação estruturada).

CREATE TABLE support_messages (
    id                  BIGSERIAL PRIMARY KEY,
    customer_id         VARCHAR(128),
    email               VARCHAR(255),
    subject             VARCHAR(255) NOT NULL,
    message             TEXT         NOT NULL,
    status              VARCHAR(32)  NOT NULL,
    category            VARCHAR(64),
    priority            VARCHAR(32),
    suggested_reply     TEXT,
    raw_ai_response     TEXT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_support_messages_status
        CHECK (status IN ('PENDING_CLASSIFICATION', 'NEEDS_REVIEW', 'CLASSIFIED')),
    CONSTRAINT ck_support_messages_category
        CHECK (category IS NULL OR category IN (
            'BILLING', 'TECHNICAL', 'SHIPPING', 'ACCOUNT', 'OTHER'
        )),
    CONSTRAINT ck_support_messages_priority
        CHECK (priority IS NULL OR priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT'))
);

CREATE INDEX idx_support_messages_status ON support_messages (status);
CREATE INDEX idx_support_messages_priority ON support_messages (priority);
CREATE INDEX idx_support_messages_created_at ON support_messages (created_at DESC);
