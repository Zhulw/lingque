-- AI Referral 接入：统计 AI 引用带来的落地页访问、会话与转化
-- 事件表：每次页面浏览/转化一条记录，用于按日趋势聚合
CREATE TABLE IF NOT EXISTS ai_referral_event (
    id            BIGINT PRIMARY KEY,
    tenant_id     BIGINT NOT NULL,
    article_id    BIGINT,
    session_id    VARCHAR(80) NOT NULL,
    platform_code VARCHAR(32) NOT NULL DEFAULT 'other',
    is_ai         BOOLEAN NOT NULL DEFAULT FALSE,
    event_type    VARCHAR(16) NOT NULL DEFAULT 'pageview',
    event_name    VARCHAR(64),
    event_value   NUMERIC(12,2) NOT NULL DEFAULT 0,
    referer_domain VARCHAR(255),
    entry_path    VARCHAR(300),
    user_agent    VARCHAR(500),
    ip            VARCHAR(64),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 会话表：按客户端会话聚合
CREATE TABLE IF NOT EXISTS ai_referral_session (
    id             BIGINT PRIMARY KEY,
    tenant_id      BIGINT NOT NULL,
    session_id     VARCHAR(80) NOT NULL,
    article_id     BIGINT,
    platform_code  VARCHAR(32) NOT NULL DEFAULT 'other',
    is_ai          BOOLEAN NOT NULL DEFAULT FALSE,
    referer_domain VARCHAR(255),
    entry_path     VARCHAR(300),
    pageviews      INT NOT NULL DEFAULT 1,
    converted      BOOLEAN NOT NULL DEFAULT FALSE,
    first_seen_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_seen_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_referral_event_tenant_date
    ON ai_referral_event (tenant_id, created_at);
CREATE INDEX IF NOT EXISTS idx_ai_referral_event_article
    ON ai_referral_event (article_id);
CREATE INDEX IF NOT EXISTS idx_ai_referral_session_tenant_platform
    ON ai_referral_session (tenant_id, platform_code);
CREATE INDEX IF NOT EXISTS idx_ai_referral_session_article
    ON ai_referral_session (article_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_referral_session_tenant_session
    ON ai_referral_session (tenant_id, session_id);
