-- Restore the canonical keyword/question library after the former V69 cleanup,
-- then add tenant-owned keyword groups for five-part combination rules.
-- No demo or template data is inserted by this migration.

CREATE TABLE IF NOT EXISTS keyword_question_item (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    brand_profile_id BIGINT,
    item_type VARCHAR(30) NOT NULL,
    keyword_type VARCHAR(60),
    question_type VARCHAR(80),
    text VARCHAR(500) NOT NULL,
    normalized_text VARCHAR(500),
    intent VARCHAR(80),
    cluster_name VARCHAR(120),
    scenario VARCHAR(120),
    priority INT NOT NULL DEFAULT 3,
    search_volume BIGINT DEFAULT 0,
    competition NUMERIC(6,4),
    trend NUMERIC(8,2),
    status VARCHAR(30) NOT NULL DEFAULT 'active',
    source_type VARCHAR(40) NOT NULL DEFAULT 'manual',
    use_for_generation BOOLEAN NOT NULL DEFAULT TRUE,
    use_for_diagnosis BOOLEAN NOT NULL DEFAULT TRUE,
    use_for_recheck BOOLEAN NOT NULL DEFAULT TRUE,
    expect_brand_mention BOOLEAN NOT NULL DEFAULT FALSE,
    source_template_id BIGINT,
    imported_from_template_at TIMESTAMPTZ,
    remark TEXT,
    deleted INT NOT NULL DEFAULT 0,
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE keyword_question_item
    ADD COLUMN IF NOT EXISTS brand_profile_id BIGINT,
    ADD COLUMN IF NOT EXISTS question_type VARCHAR(80),
    ADD COLUMN IF NOT EXISTS use_for_generation BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS use_for_diagnosis BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS use_for_recheck BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS expect_brand_mention BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS source_template_id BIGINT,
    ADD COLUMN IF NOT EXISTS imported_from_template_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS remark TEXT,
    ADD COLUMN IF NOT EXISTS created_by BIGINT;

CREATE INDEX IF NOT EXISTS idx_keyword_question_tenant
    ON keyword_question_item (tenant_id, deleted, item_type, keyword_type, status);

CREATE INDEX IF NOT EXISTS idx_keyword_question_cluster
    ON keyword_question_item (tenant_id, deleted, cluster_name);

CREATE INDEX IF NOT EXISTS idx_keyword_question_usage
    ON keyword_question_item (tenant_id, deleted, use_for_generation, use_for_diagnosis, use_for_recheck);

CREATE UNIQUE INDEX IF NOT EXISTS uk_keyword_question_text
    ON keyword_question_item (tenant_id, lower(text))
    WHERE deleted = 0;

-- V12 originally copied these records. Run the copy again because V69 may have
-- removed the destination table in installations using out-of-order migrations.
INSERT INTO keyword_question_item (
    id, tenant_id, item_type, keyword_type, text, normalized_text,
    priority, search_volume, competition, trend, status, source_type,
    deleted, created_at, updated_at
)
SELECT
    id,
    tenant_id,
    CASE WHEN lower(COALESCE(category, '')) = 'question' THEN 'question' ELSE 'keyword' END,
    COALESCE(NULLIF(lower(category), ''), 'core'),
    word,
    lower(word),
    3,
    COALESCE(search_volume, 0),
    competition,
    trend,
    lower(COALESCE(status, 'active')),
    'legacy_keyword',
    deleted,
    created_at,
    updated_at
FROM keyword
WHERE deleted = 0
ON CONFLICT DO NOTHING;

CREATE TABLE IF NOT EXISTS keyword_group (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    business_type VARCHAR(80),
    core_business VARCHAR(160),
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'draft',
    terms_json TEXT NOT NULL DEFAULT '{}',
    combination_rules_json TEXT NOT NULL DEFAULT '["1234","134","234","12345","1345"]',
    created_by BIGINT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_keyword_group_name
    ON keyword_group (tenant_id, lower(name))
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_keyword_group_tenant_status
    ON keyword_group (tenant_id, deleted, status, updated_at DESC);
