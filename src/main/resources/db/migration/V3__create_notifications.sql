CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    client_id UUID NOT NULL,
    idempotency_key VARCHAR(255) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    subject VARCHAR(255),
    message TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notifications_client
        FOREIGN KEY (client_id) REFERENCES clients(id),

    CONSTRAINT uq_notifications_client_idempotency
        UNIQUE (client_id, idempotency_key),

    CONSTRAINT chk_notifications_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'SENT',
            'PARTIALLY_FAILED',
            'FAILED'
        ))
);

CREATE INDEX idx_notifications_client_created_at
    ON notifications(client_id, created_at DESC);
    