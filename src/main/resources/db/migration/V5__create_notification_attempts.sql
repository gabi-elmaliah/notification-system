CREATE TABLE notification_attempts (
    id UUID PRIMARY KEY,
    channel_id UUID NOT NULL,
    attempt_number INTEGER NOT NULL,
    provider VARCHAR(100) NOT NULL,
    provider_message_id TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PROCESSING',
    error_code VARCHAR(100),
    error_message TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,

    CONSTRAINT fk_notification_attempts_channel
        FOREIGN KEY (channel_id)
        REFERENCES notification_channels(id),

    CONSTRAINT uq_notification_attempts_number
        UNIQUE (channel_id, attempt_number),

    CONSTRAINT chk_notification_attempts_number
        CHECK (attempt_number > 0),

    CONSTRAINT chk_notification_attempts_status
        CHECK (status IN (
            'PROCESSING',
            'SENT',
            'FAILED',
            'UNKNOWN'
        )),

    CONSTRAINT chk_notification_attempts_completion
        CHECK (
            (status = 'PROCESSING' AND completed_at IS NULL)
            OR
            (status <> 'PROCESSING' AND completed_at IS NOT NULL)
        ),

    CONSTRAINT chk_notification_attempts_timestamps
        CHECK (
            completed_at IS NULL
            OR completed_at >= started_at
        )
);