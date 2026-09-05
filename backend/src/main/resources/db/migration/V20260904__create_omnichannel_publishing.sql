-- 多平台图文发布中心：平台能力由平台管理员维护，账号与任务严格按租户隔离。
CREATE TABLE IF NOT EXISTS omnichannel_platform_config (
    platform VARCHAR(32) PRIMARY KEY,
    display_name VARCHAR(100) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    capability VARCHAR(32) NOT NULL DEFAULT 'ASSISTED',
    capability_note VARCHAR(500),
    docs_url TEXT,
    auth_url TEXT,
    token_url TEXT,
    api_base_url TEXT,
    client_id TEXT,
    client_secret TEXT,
    scopes TEXT,
    client_id_param VARCHAR(64) NOT NULL DEFAULT 'client_key',
    client_secret_param VARCHAR(64) NOT NULL DEFAULT 'client_secret',
    code_param VARCHAR(64) NOT NULL DEFAULT 'code',
    access_token_path VARCHAR(200) NOT NULL DEFAULT 'data.access_token',
    refresh_token_path VARCHAR(200) NOT NULL DEFAULT 'data.refresh_token',
    open_id_path VARCHAR(200) NOT NULL DEFAULT 'data.open_id',
    expires_in_path VARCHAR(200) NOT NULL DEFAULT 'data.expires_in',
    max_accounts_per_tenant INTEGER NOT NULL DEFAULT 5,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO omnichannel_platform_config
    (platform, display_name, enabled, capability, capability_note, docs_url, auth_url, token_url,
     api_base_url, scopes, max_accounts_per_tenant)
VALUES
    ('DOUYIN', '抖音', FALSE, 'DIRECT',
     '需在抖音开放平台完成“代替用户发布内容到抖音”能力审核，并由企业用户授权。',
     'https://developer.open-douyin.com/docs/resource/zh-CN/dop/develop/openapi/video-management/douyin/create-image-text/create-image-text',
     'https://open.douyin.com/platform/oauth/connect/',
     'https://open.douyin.com/oauth/access_token/',
     'https://open.douyin.com', 'video.create.bind', 5),
    ('XIAOHONGSHU', '小红书', TRUE, 'ASSISTED',
     '官方公开能力当前以引导用户发布笔记为主，系统生成适配内容并由用户确认发布。',
     'https://miniapp.xiaohongshu.com/docs/api-backend/get-api-rmp-session', NULL, NULL, NULL, NULL, 5),
    ('TOUTIAO', '今日头条', TRUE, 'ASSISTED',
     '官方开放平台公开发布方案当前不支持图文文章，系统提供一键复制与发布辅助。',
     'https://open.douyin.com/platform/resource/docs/ability/content-management/toutiao-publish-solution', NULL, NULL, NULL, NULL, 5)
ON CONFLICT (platform) DO NOTHING;

CREATE TABLE IF NOT EXISTS omnichannel_account (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    platform VARCHAR(32) NOT NULL REFERENCES omnichannel_platform_config(platform),
    account_name VARCHAR(120) NOT NULL,
    external_account_id VARCHAR(200),
    access_token TEXT,
    refresh_token TEXT,
    expires_at TIMESTAMPTZ,
    authorization_mode VARCHAR(32) NOT NULL DEFAULT 'OAUTH',
    auth_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    last_checked_at TIMESTAMPTZ,
    last_error VARCHAR(500),
    created_by BIGINT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_omnichannel_account_tenant_platform_name
    ON omnichannel_account(tenant_id, platform, account_name) WHERE deleted = 0;
CREATE INDEX IF NOT EXISTS idx_omnichannel_account_tenant
    ON omnichannel_account(tenant_id, platform, auth_status) WHERE deleted = 0;

CREATE TABLE IF NOT EXISTS omnichannel_oauth_state (
    state_hash VARCHAR(128) PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    platform VARCHAR(32) NOT NULL,
    account_name VARCHAR(120),
    redirect_uri TEXT NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_omnichannel_oauth_state_expiry
    ON omnichannel_oauth_state(expires_at);

CREATE TABLE IF NOT EXISTS omnichannel_publish_job (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    title VARCHAR(500) NOT NULL,
    content_snapshot TEXT NOT NULL,
    schedule_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    status VARCHAR(32) NOT NULL DEFAULT 'SCHEDULED',
    risk_confirmed BOOLEAN NOT NULL DEFAULT FALSE,
    created_by BIGINT NOT NULL,
    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ,
    success_count INTEGER NOT NULL DEFAULT 0,
    failed_count INTEGER NOT NULL DEFAULT 0,
    assisted_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_omnichannel_job_due
    ON omnichannel_publish_job(status, schedule_at);
CREATE INDEX IF NOT EXISTS idx_omnichannel_job_tenant
    ON omnichannel_publish_job(tenant_id, created_at DESC);

CREATE TABLE IF NOT EXISTS omnichannel_publish_delivery (
    id BIGINT PRIMARY KEY,
    job_id BIGINT NOT NULL REFERENCES omnichannel_publish_job(id) ON DELETE CASCADE,
    tenant_id BIGINT NOT NULL,
    account_id BIGINT NOT NULL REFERENCES omnichannel_account(id),
    platform VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    publish_url TEXT,
    external_id VARCHAR(200),
    assist_payload JSONB NOT NULL DEFAULT '{}'::jsonb,
    error_code VARCHAR(100),
    error_message VARCHAR(1000),
    attempts INTEGER NOT NULL DEFAULT 0,
    next_retry_at TIMESTAMPTZ,
    confirmed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_omnichannel_delivery_job
    ON omnichannel_publish_delivery(job_id, status);
CREATE INDEX IF NOT EXISTS idx_omnichannel_delivery_retry
    ON omnichannel_publish_delivery(status, next_retry_at);
