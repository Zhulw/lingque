CREATE TABLE IF NOT EXISTS acquisition_platform_connection (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    platform VARCHAR(24) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'pending',
    scopes TEXT,
    external_account_id VARCHAR(200),
    external_account_name VARCHAR(200),
    authorized_at TIMESTAMPTZ,
    expires_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, platform)
);

CREATE INDEX IF NOT EXISTS idx_acquisition_connection_tenant_status
    ON acquisition_platform_connection (tenant_id, status);
