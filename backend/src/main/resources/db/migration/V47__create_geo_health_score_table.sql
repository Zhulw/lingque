CREATE TABLE IF NOT EXISTS geo_health_score (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    total_score INTEGER DEFAULT 0,
    knowledge_completeness_score INTEGER DEFAULT 0,
    content_ai_friendly_score INTEGER DEFAULT 0,
    schema_coverage_score INTEGER DEFAULT 0,
    ai_engine_visibility_score INTEGER DEFAULT 0,
    knowledge_item_count INTEGER DEFAULT 0,
    knowledge_completeness_rate DECIMAL(5,2) DEFAULT 0,
    content_health_avg_score INTEGER DEFAULT 0,
    content_article_count INTEGER DEFAULT 0,
    schema_tagged_count INTEGER DEFAULT 0,
    schema_total_count INTEGER DEFAULT 0,
    schema_coverage_rate DECIMAL(5,2) DEFAULT 0,
    ai_engine_count INTEGER DEFAULT 0,
    ai_visibility_rate DECIMAL(5,2) DEFAULT 0,
    evaluation_note TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    deleted INTEGER DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_geo_health_score_tenant_id ON geo_health_score(tenant_id);
CREATE INDEX IF NOT EXISTS idx_geo_health_score_created_at ON geo_health_score(created_at);