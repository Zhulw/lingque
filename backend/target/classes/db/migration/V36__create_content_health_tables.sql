-- V36: 内容健康评分
CREATE TABLE IF NOT EXISTS content_health_audit (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    title VARCHAR(512),
    source_url VARCHAR(1024),
    article_id BIGINT,
    content TEXT,
    total_score INTEGER NOT NULL DEFAULT 0,
    structure_score INTEGER NOT NULL DEFAULT 0,
    authority_score INTEGER NOT NULL DEFAULT 0,
    entity_clarity_score INTEGER NOT NULL DEFAULT 0,
    qa_match_score INTEGER NOT NULL DEFAULT 0,
    freshness_score INTEGER NOT NULL DEFAULT 0,
    structure_suggestion TEXT,
    authority_suggestion TEXT,
    entity_clarity_suggestion TEXT,
    qa_match_suggestion TEXT,
    freshness_suggestion TEXT,
    overall_suggestion TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'COMPLETED',
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_content_health_tenant ON content_health_audit(tenant_id, total_score, deleted);
