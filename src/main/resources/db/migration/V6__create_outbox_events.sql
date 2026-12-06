CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    notification_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    topic VARCHAR(255) NOT NULL,
    message_key VARCHAR(255) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    retry_count INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processing_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ,

    CONSTRAINT fk_outbox_events_notification
        FOREIGN KEY (notification_id)
        REFERENCES notifications(id),

    CONSTRAINT chk_outbox_events_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'PUBLISHED',
            'FAILED'
        )),

    CONSTRAINT chk_outbox_events_retry_count
        CHECK (retry_count >= 0),

    CONSTRAINT chk_outbox_events_processing
        CHECK (
            status <> 'PROCESSING'
            OR processing_until IS NOT NULL
        ),

    CONSTRAINT chk_outbox_events_published
        CHECK (
            status <> 'PUBLISHED'
            OR published_at IS NOT NULL
        )
);

CREATE INDEX idx_outbox_events_pending
    ON outbox_events(next_retry_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_outbox_events_processing
    ON outbox_events(processing_until)
    WHERE status = 'PROCESSING';

CREATE INDEX idx_outbox_events_notification_id
    ON outbox_events(notification_id);