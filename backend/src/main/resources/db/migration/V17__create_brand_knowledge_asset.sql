CREATE TABLE IF NOT EXISTS brand_knowledge_asset (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    brand_profile_id BIGINT,
    knowledge_item_id BIGINT,
    file_id BIGINT NOT NULL,
    asset_type VARCHAR(40) NOT NULL DEFAULT 'document',
    asset_role VARCHAR(60) NOT NULL DEFAULT 'source_material',
    title VARCHAR(255),
    description TEXT,
    sort_order INT NOT NULL DEFAULT 0,
    deleted INT NOT NULL DEFAULT 0,
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_brand_asset_tenant
    ON brand_knowledge_asset (tenant_id, deleted, asset_type, asset_role);

CREATE INDEX IF NOT EXISTS idx_brand_asset_profile
    ON brand_knowledge_asset (tenant_id, brand_profile_id, deleted);

CREATE INDEX IF NOT EXISTS idx_brand_asset_item
    ON brand_knowledge_asset (tenant_id, knowledge_item_id, deleted);

CREATE INDEX IF NOT EXISTS idx_brand_asset_file
    ON brand_knowledge_asset (tenant_id, file_id, deleted);
