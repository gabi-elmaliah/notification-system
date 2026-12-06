CREATE TABLE webhook_attempts (
    id UUID PRIMARY KEY,
    webhook_delivery_id UUID NOT NULL
        REFERENCES webhook_deliveries(id),
    attempt_number INTEGER NOT NULL,
    http_status_code INTEGER,
    error_message TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,

    CONSTRAINT uq_webhook_attempts_number
        UNIQUE (webhook_delivery_id, attempt_number),

    CONSTRAINT chk_webhook_attempts_number
        CHECK (attempt_number > 0),

    CONSTRAINT chk_webhook_attempts_http_status
        CHECK (http_status_code BETWEEN 100 AND 599),

    CONSTRAINT chk_webhook_attempts_timestamps
        CHECK (
            completed_at IS NULL
            OR completed_at >= started_at
        )
);