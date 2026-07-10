-- V37: 多语言跨境 GEO
-- 目标市场配置
CREATE TABLE IF NOT EXISTS geo_locale (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    locale VARCHAR(32) NOT NULL,
    language VARCHAR(64) NOT NULL,
    region VARCHAR(128),
    target_engines_json TEXT,
    keywords_json TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_geo_locale_tenant ON geo_locale(tenant_id, deleted);

-- 跨境检测记录
CREATE TABLE IF NOT EXISTS cross_border_run (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    locale_id BIGINT NOT NULL,
    locale VARCHAR(32),
    status VARCHAR(32) NOT NULL DEFAULT 'RUNNING',
    visibility_score NUMERIC(6,2),
    brand_mention_rate NUMERIC(6,4),
    recommend_rate NUMERIC(6,4),
    total_queries INTEGER DEFAULT 0,
    success_queries INTEGER DEFAULT 0,
    ai_suggestion TEXT,
    result_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMP,
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_cross_border_run_tenant ON cross_border_run(tenant_id, locale_id, created_at DESC);
