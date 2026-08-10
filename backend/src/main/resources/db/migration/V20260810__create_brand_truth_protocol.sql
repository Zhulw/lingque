-- Lingque Brand Truth Protocol BTP 1.0.
ALTER TABLE brand_knowledge_item
    ADD COLUMN IF NOT EXISTS governance_status VARCHAR(32) NOT NULL DEFAULT 'unreviewed',
    ADD COLUMN IF NOT EXISTS risk_level VARCHAR(16) NOT NULL DEFAULT 'medium',
    ADD COLUMN IF NOT EXISTS market_scope VARCHAR(120) NOT NULL DEFAULT 'global',
    ADD COLUMN IF NOT EXISTS locale VARCHAR(32) NOT NULL DEFAULT 'zh-CN',
    ADD COLUMN IF NOT EXISTS owner_user_id BIGINT,
    ADD COLUMN IF NOT EXISTS verified_by BIGINT,
    ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS review_due_at TIMESTAMPTZ;

UPDATE brand_knowledge_item
SET owner_user_id = created_by
WHERE owner_user_id IS NULL AND created_by IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_brand_truth_governance
    ON brand_knowledge_item (tenant_id, deleted, governance_status, review_due_at);

CREATE INDEX IF NOT EXISTS idx_brand_truth_owner
    ON brand_knowledge_item (tenant_id, owner_user_id, deleted);

CREATE TABLE IF NOT EXISTS brand_truth_review_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    knowledge_item_id BIGINT NOT NULL,
    action VARCHAR(32) NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    note VARCHAR(1000),
    operator_user_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_brand_truth_review_item
    ON brand_truth_review_record (tenant_id, knowledge_item_id, created_at DESC);
