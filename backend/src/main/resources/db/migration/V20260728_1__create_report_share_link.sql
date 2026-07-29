CREATE TABLE IF NOT EXISTS report_share_link (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    run_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL,
    CONSTRAINT uk_report_share_link_token_hash UNIQUE (token_hash)
);

CREATE INDEX IF NOT EXISTS idx_report_share_link_tenant_run
    ON report_share_link (tenant_id, run_id);

CREATE INDEX IF NOT EXISTS idx_report_share_link_expires
    ON report_share_link (expires_at);
