CREATE TABLE webhook_deliveries (
    id UUID PRIMARY KEY,
    subscription_id UUID NOT NULL
        REFERENCES webhook_subscriptions(id),
    notification_id UUID NOT NULL
        REFERENCES notifications(id),
    channel_id UUID
        REFERENCES notification_channels(id),
    event_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processing_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivered_at TIMESTAMPTZ,

    CONSTRAINT uq_webhook_delivery_event
        UNIQUE (subscription_id, event_id),

    CONSTRAINT chk_webhook_deliveries_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'RETRY_PENDING',
            'DELIVERED',
            'FAILED'
        )),

    CONSTRAINT chk_webhook_deliveries_attempt_count
        CHECK (attempt_count >= 0),

    CONSTRAINT chk_webhook_deliveries_processing
        CHECK (
            status <> 'PROCESSING'
            OR processing_until IS NOT NULL
        ),

    CONSTRAINT chk_webhook_deliveries_delivered
        CHECK (
            status <> 'DELIVERED'
            OR delivered_at IS NOT NULL
        )
);

CREATE INDEX idx_webhook_deliveries_pending
    ON webhook_deliveries(next_retry_at)
    WHERE status IN ('PENDING', 'RETRY_PENDING');

CREATE INDEX idx_webhook_deliveries_processing
    ON webhook_deliveries(processing_until)
    WHERE status = 'PROCESSING';

CREATE INDEX idx_webhook_deliveries_notification
    ON webhook_deliveries(notification_id);