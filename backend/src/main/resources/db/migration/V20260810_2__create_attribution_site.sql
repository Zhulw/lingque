CREATE TABLE IF NOT EXISTS ai_attribution_site (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    domain VARCHAR(255) NOT NULL,
    site_key VARCHAR(64) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'pending',
    auto_track_forms BOOLEAN NOT NULL DEFAULT TRUE,
    last_event_at TIMESTAMPTZ,
    last_event_type VARCHAR(32),
    created_by BIGINT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_attribution_site_key
    ON ai_attribution_site (site_key);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_attribution_site_tenant_domain
    ON ai_attribution_site (tenant_id, domain)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_ai_attribution_site_tenant
    ON ai_attribution_site (tenant_id, deleted, created_at DESC);

ALTER TABLE ai_referral_event
    ADD COLUMN IF NOT EXISTS site_id BIGINT;

ALTER TABLE ai_referral_session
    ADD COLUMN IF NOT EXISTS site_id BIGINT;

CREATE INDEX IF NOT EXISTS idx_ai_referral_event_site
    ON ai_referral_event (tenant_id, site_id, created_at DESC);
