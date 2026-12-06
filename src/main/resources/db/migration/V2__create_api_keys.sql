CREATE TABLE api_keys (
    id UUID PRIMARY KEY,
    client_id UUID NOT NULL,
    key_hash VARCHAR(64) NOT NULL,
    key_prefix VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_api_keys_client
        FOREIGN KEY (client_id) REFERENCES clients(id),

    CONSTRAINT uq_api_keys_key_hash
        UNIQUE (key_hash),

    CONSTRAINT chk_api_keys_status
        CHECK (status IN ('ACTIVE', 'REVOKED')),

    CONSTRAINT chk_api_keys_revocation
        CHECK (
            (status = 'ACTIVE' AND revoked_at IS NULL)
            OR
            (status = 'REVOKED' AND revoked_at IS NOT NULL)
        )
);

CREATE INDEX idx_api_keys_client_id
    ON api_keys(client_id);