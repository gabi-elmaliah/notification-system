CREATE TABLE webhook_subscriptions (
    id UUID PRIMARY KEY,
    client_id UUID NOT NULL REFERENCES clients(id),
    url TEXT NOT NULL,
    event_types VARCHAR(100)[] NOT NULL,
    signing_secret_encrypted TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_webhook_subscriptions_status
        CHECK (status IN ('ACTIVE', 'INACTIVE')),

    CONSTRAINT chk_webhook_subscriptions_event_types
        CHECK (cardinality(event_types) > 0)
);

CREATE INDEX idx_webhook_subscriptions_active_client
    ON webhook_subscriptions(client_id)
    WHERE status = 'ACTIVE';