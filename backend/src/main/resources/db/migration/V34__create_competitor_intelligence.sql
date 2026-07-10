-- V34: 竞品情报分析中心
-- 竞品档案表
CREATE TABLE IF NOT EXISTS competitor_profile (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    aliases_json TEXT,
    domain VARCHAR(256),
    industry VARCHAR(128),
    keywords_json TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_competitor_profile_tenant ON competitor_profile(tenant_id, deleted);

-- 竞品对标快照表（定时采集）
CREATE TABLE IF NOT EXISTS competitor_benchmark (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    competitor_id BIGINT NOT NULL,
    snapshot_date DATE NOT NULL,
    visibility_score NUMERIC(6,2),
    brand_mention_rate NUMERIC(6,4),
    recommend_rate NUMERIC(6,4),
    first_place_rate NUMERIC(6,4),
    citation_count INTEGER DEFAULT 0,
    source_count INTEGER DEFAULT 0,
    top_topics_json TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_competitor_benchmark_lookup ON competitor_benchmark(tenant_id, competitor_id, snapshot_date);

-- 内容差距分析表
CREATE TABLE IF NOT EXISTS competitor_content_gap (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    competitor_id BIGINT NOT NULL,
    topic VARCHAR(512) NOT NULL,
    gap_type VARCHAR(32) NOT NULL DEFAULT 'MISSING',
    severity VARCHAR(16) NOT NULL DEFAULT 'MEDIUM',
    ai_suggestion TEXT,
    related_keywords TEXT,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_content_gap_tenant ON competitor_content_gap(tenant_id, status, deleted);
