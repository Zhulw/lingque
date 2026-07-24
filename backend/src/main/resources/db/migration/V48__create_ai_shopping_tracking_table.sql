CREATE TABLE IF NOT EXISTS ai_shopping_tracking (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    platform VARCHAR(50) NOT NULL,
    keyword VARCHAR(200) NOT NULL,
    brand_name VARCHAR(100),
    appears_in_result BOOLEAN DEFAULT false,
    ranking_position INTEGER DEFAULT 0,
    mention_type VARCHAR(50),
    competitor_info JSONB,
    raw_response TEXT,
    status VARCHAR(20) DEFAULT 'PENDING',
    error_message TEXT,
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    deleted INTEGER DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_shopping_tracking_tenant_platform ON ai_shopping_tracking(tenant_id, platform);
CREATE INDEX IF NOT EXISTS idx_ai_shopping_tracking_keyword ON ai_shopping_tracking(keyword);