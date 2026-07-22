CREATE TABLE IF NOT EXISTS brand_knowledge_asset_relation (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    brand_profile_id BIGINT,
    asset_id BIGINT NOT NULL,
    knowledge_item_id BIGINT NOT NULL,
    relation_type VARCHAR(64) NOT NULL DEFAULT 'evidence',
    evidence_strength INTEGER NOT NULL DEFAULT 3,
    quote_text TEXT,
    page_no INTEGER,
    remark TEXT,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_bkar_tenant_asset
    ON brand_knowledge_asset_relation (tenant_id, asset_id, deleted);

CREATE INDEX IF NOT EXISTS idx_bkar_tenant_item
    ON brand_knowledge_asset_relation (tenant_id, knowledge_item_id, deleted);

CREATE INDEX IF NOT EXISTS idx_bkar_tenant_brand
    ON brand_knowledge_asset_relation (tenant_id, brand_profile_id, deleted);

CREATE UNIQUE INDEX IF NOT EXISTS uk_bkar_asset_item_active
    ON brand_knowledge_asset_relation (tenant_id, asset_id, knowledge_item_id)
    WHERE deleted = FALSE;
