CREATE TABLE IF NOT EXISTS geo_technical_audit (
    id              BIGINT PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT,
    url             VARCHAR(1200) NOT NULL,
    final_url       VARCHAR(1200),
    score           INT NOT NULL DEFAULT 0,
    level           VARCHAR(24) NOT NULL DEFAULT 'needs_work',
    http_status     INT,
    response_time_ms BIGINT,
    checks_json     TEXT,
    priority_fixes_json TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_geo_technical_audit_tenant_created
    ON geo_technical_audit (tenant_id, created_at DESC);

ALTER TABLE visibility_run
    ADD COLUMN IF NOT EXISTS methodology_version VARCHAR(32) NOT NULL DEFAULT 'v1.0',
    ADD COLUMN IF NOT EXISTS confidence_score NUMERIC(8,2),
    ADD COLUMN IF NOT EXISTS evidence_completeness_rate NUMERIC(8,4);

ALTER TABLE visibility_response
    ADD COLUMN IF NOT EXISTS evidence_hash VARCHAR(64),
    ADD COLUMN IF NOT EXISTS collection_method VARCHAR(32) NOT NULL DEFAULT 'api',
    ADD COLUMN IF NOT EXISTS evidence_complete BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE visibility_response
SET evidence_complete = (
        status = 'success'
        AND answer IS NOT NULL
        AND length(trim(answer)) > 0
    ),
    evidence_hash = md5(COALESCE(provider, '') || '|' || COALESCE(model, '') || '|' || COALESCE(question, '') || '|' || COALESCE(answer, ''))
WHERE evidence_hash IS NULL;
