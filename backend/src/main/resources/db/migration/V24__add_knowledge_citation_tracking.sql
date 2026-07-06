ALTER TABLE brand_knowledge_item
    ADD COLUMN IF NOT EXISTS citation_count BIGINT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_brand_knowledge_citation
    ON brand_knowledge_item (tenant_id, citation_count DESC);

CREATE TABLE IF NOT EXISTS article_knowledge_usage (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    generation_record_id BIGINT,
    knowledge_item_id BIGINT NOT NULL,
    knowledge_item_title VARCHAR(255),
    knowledge_item_category VARCHAR(40),
    usage_type VARCHAR(40) NOT NULL DEFAULT 'forced',
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_knowledge_usage_article
    ON article_knowledge_usage (tenant_id, article_id, deleted);

CREATE INDEX IF NOT EXISTS idx_article_knowledge_usage_item
    ON article_knowledge_usage (tenant_id, knowledge_item_id, deleted);
