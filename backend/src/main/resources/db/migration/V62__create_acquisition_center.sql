CREATE TABLE IF NOT EXISTS acquisition_campaign (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    name VARCHAR(160) NOT NULL,
    campaign_type VARCHAR(24) NOT NULL,
    platform VARCHAR(24) NOT NULL DEFAULT 'douyin',
    keywords TEXT,
    city VARCHAR(80),
    radius_km INTEGER,
    target_industry VARCHAR(160),
    watch_accounts TEXT,
    message_template TEXT,
    auto_reply_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(24) NOT NULL DEFAULT 'draft',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_acquisition_campaign_tenant
    ON acquisition_campaign (tenant_id, status, created_at DESC);

CREATE TABLE IF NOT EXISTS acquisition_lead (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    campaign_id BIGINT REFERENCES acquisition_campaign(id) ON DELETE CASCADE,
    platform VARCHAR(24) NOT NULL,
    source_type VARCHAR(24) NOT NULL,
    source_url VARCHAR(1000),
    public_handle VARCHAR(160),
    display_name VARCHAR(160),
    public_content TEXT,
    intent_score INTEGER NOT NULL DEFAULT 0,
    intent_level VARCHAR(16) NOT NULL DEFAULT 'low',
    intent_reason VARCHAR(500),
    outreach_status VARCHAR(24) NOT NULL DEFAULT 'pending_review',
    consent_status VARCHAR(24) NOT NULL DEFAULT 'unknown',
    last_contact_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, platform, source_url, public_handle)
);

CREATE INDEX IF NOT EXISTS idx_acquisition_lead_tenant_score
    ON acquisition_lead (tenant_id, intent_score DESC, created_at DESC);

CREATE TABLE IF NOT EXISTS acquisition_touchpoint (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    lead_id BIGINT NOT NULL REFERENCES acquisition_lead(id) ON DELETE CASCADE,
    direction VARCHAR(12) NOT NULL,
    channel VARCHAR(24) NOT NULL,
    content TEXT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'draft',
    approved_by BIGINT,
    sent_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_acquisition_touchpoint_lead
    ON acquisition_touchpoint (tenant_id, lead_id, created_at DESC);
