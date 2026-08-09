-- 监测计划：用户自定义的定时可见度监测计划（频率/启用开关/下次执行时间）
CREATE TABLE IF NOT EXISTS monitoring_plan (
    id              BIGINT PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT,
    name            VARCHAR(160) NOT NULL,
    brand_name      VARCHAR(120) NOT NULL,
    brand_domain    VARCHAR(255),
    questions_json  TEXT,
    providers_json  TEXT,
    frequency       VARCHAR(16) NOT NULL DEFAULT 'DAILY',
    enabled         SMALLINT NOT NULL DEFAULT 1,
    last_run_at     TIMESTAMPTZ,
    next_run_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_task_id    BIGINT,
    error_message   TEXT,
    deleted         SMALLINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_monitoring_plan_tenant ON monitoring_plan(tenant_id);
CREATE INDEX IF NOT EXISTS idx_monitoring_plan_next_run ON monitoring_plan(next_run_at);
CREATE INDEX IF NOT EXISTS idx_monitoring_plan_deleted ON monitoring_plan(deleted);

-- 市场设置：租户级市场/语言/目标客户上下文，注入可见度监测与内容生成
CREATE TABLE IF NOT EXISTS market_setting (
    id                      BIGINT PRIMARY KEY,
    tenant_id               BIGINT NOT NULL,
    countries_json          TEXT,
    languages_json          TEXT,
    priority_countries_json TEXT,
    target_users            VARCHAR(255),
    industry                VARCHAR(160),
    goals                   TEXT,
    deleted                 SMALLINT NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_market_setting_tenant ON market_setting(tenant_id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_market_setting_tenant ON market_setting(tenant_id) WHERE deleted = 0;
