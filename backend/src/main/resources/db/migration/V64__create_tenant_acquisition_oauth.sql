CREATE TABLE IF NOT EXISTS acquisition_platform_template (
    platform VARCHAR(24) PRIMARY KEY,
    label VARCHAR(80) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    authorization_url VARCHAR(1000),
    token_url VARCHAR(1000),
    scopes VARCHAR(2000),
    client_id_parameter VARCHAR(80) NOT NULL DEFAULT 'client_id',
    client_secret_parameter VARCHAR(80) NOT NULL DEFAULT 'client_secret',
    access_token_field VARCHAR(160) NOT NULL DEFAULT 'access_token',
    refresh_token_field VARCHAR(160) NOT NULL DEFAULT 'refresh_token',
    expires_in_field VARCHAR(160) NOT NULL DEFAULT 'expires_in',
    updated_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO acquisition_platform_template (platform, label, enabled) VALUES
    ('douyin', '抖音', TRUE),
    ('kuaishou', '快手', TRUE),
    ('xiaohongshu', '小红书', TRUE),
    ('wechat_channels', '微信视频号', TRUE)
ON CONFLICT (platform) DO NOTHING;

ALTER TABLE acquisition_platform_connection
    ADD COLUMN IF NOT EXISTS app_id VARCHAR(400),
    ADD COLUMN IF NOT EXISTS app_secret_encrypted TEXT,
    ADD COLUMN IF NOT EXISTS access_token_encrypted TEXT,
    ADD COLUMN IF NOT EXISTS refresh_token_encrypted TEXT,
    ADD COLUMN IF NOT EXISTS token_type VARCHAR(80),
    ADD COLUMN IF NOT EXISTS created_by BIGINT,
    ADD COLUMN IF NOT EXISTS error_message VARCHAR(1000);

CREATE TABLE IF NOT EXISTS acquisition_oauth_state (
    state_hash CHAR(64) PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    platform VARCHAR(24) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_acquisition_oauth_state_expiry
    ON acquisition_oauth_state (expires_at, consumed_at);
