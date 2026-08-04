-- 内容任务负责人与截止时间
ALTER TABLE article ADD COLUMN IF NOT EXISTS assignee_id BIGINT;
ALTER TABLE article ADD COLUMN IF NOT EXISTS assignee_name VARCHAR(120);
ALTER TABLE article ADD COLUMN IF NOT EXISTS due_date TIMESTAMP;
CREATE INDEX IF NOT EXISTS idx_article_assignee ON article (tenant_id, assignee_id);

-- 集成中心：第三方集成配置（Webhook / 机器人 / API Key 等）
CREATE TABLE IF NOT EXISTS integration_config (
    id                BIGINT PRIMARY KEY,
    tenant_id         BIGINT NOT NULL,
    user_id           BIGINT,
    type              VARCHAR(32) NOT NULL,
    name              VARCHAR(120) NOT NULL,
    enabled           SMALLINT NOT NULL DEFAULT 1,
    config_json       TEXT,
    status            VARCHAR(32) NOT NULL DEFAULT 'not_connected',
    last_test_at      TIMESTAMPTZ,
    last_test_message TEXT,
    deleted           SMALLINT NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_integration_config_tenant ON integration_config (tenant_id);
CREATE INDEX IF NOT EXISTS idx_integration_config_deleted ON integration_config (deleted);

-- 单点登录：OAuth2/OIDC 授权码流配置（租户级）
CREATE TABLE IF NOT EXISTS sso_config (
    id               BIGINT PRIMARY KEY,
    tenant_id        BIGINT NOT NULL,
    provider_name    VARCHAR(80) NOT NULL,
    provider_type    VARCHAR(32) NOT NULL,
    client_id        VARCHAR(255) NOT NULL,
    client_secret    TEXT,
    authorization_uri VARCHAR(500),
    token_uri        VARCHAR(500),
    userinfo_uri     VARCHAR(500),
    scopes           VARCHAR(255),
    enabled          SMALLINT NOT NULL DEFAULT 1,
    auto_create_user SMALLINT NOT NULL DEFAULT 0,
    deleted          SMALLINT NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_sso_config_tenant ON sso_config (tenant_id);
CREATE INDEX IF NOT EXISTS idx_sso_config_deleted ON sso_config (deleted);
