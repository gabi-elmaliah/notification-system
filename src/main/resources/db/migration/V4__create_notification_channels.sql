CREATE TABLE notification_channels (
    id UUID PRIMARY KEY,
    notification_id UUID NOT NULL,
    channel_type VARCHAR(20) NOT NULL,
    recipient TEXT NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    attempt_count INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMPTZ,
    processing_until TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMPTZ,

    CONSTRAINT fk_notification_channels_notification
        FOREIGN KEY (notification_id)
        REFERENCES notifications(id),

    CONSTRAINT uq_notification_channels_type
        UNIQUE (notification_id, channel_type),

    CONSTRAINT chk_notification_channels_type
        CHECK (channel_type IN ('EMAIL', 'SMS', 'PUSH')),

    CONSTRAINT chk_notification_channels_status
        CHECK (status IN (
            'PENDING',
            'PROCESSING',
            'RETRY_PENDING',
            'SENT',
            'FAILED'
        )),

    CONSTRAINT chk_notification_channels_attempt_count
        CHECK (attempt_count >= 0),

    CONSTRAINT chk_notification_channels_retry
        CHECK (
            status <> 'RETRY_PENDING'
            OR next_retry_at IS NOT NULL
        ),

    CONSTRAINT chk_notification_channels_processing
        CHECK (
            status <> 'PROCESSING'
            OR processing_until IS NOT NULL
        ),

    CONSTRAINT chk_notification_channels_sent
        CHECK (
            status <> 'SENT'
            OR sent_at IS NOT NULL
        )
);

CREATE INDEX idx_notification_channels_retry
    ON notification_channels(next_retry_at)
    WHERE status = 'RETRY_PENDING';

CREATE INDEX idx_notification_channels_processing
    ON notification_channels(processing_until)
    WHERE status = 'PROCESSING';