CREATE TABLE IF NOT EXISTS ai_employee_profile (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, name VARCHAR(120) NOT NULL,
    role_name VARCHAR(120) NOT NULL, avatar VARCHAR(32), disclosure_text VARCHAR(300) NOT NULL,
    persona TEXT, knowledge_text TEXT, reply_rules TEXT, enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_by BIGINT, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_ai_employee_tenant ON ai_employee_profile (tenant_id, enabled);

CREATE TABLE IF NOT EXISTS private_customer (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, name VARCHAR(160) NOT NULL,
    platform VARCHAR(32) NOT NULL, external_id VARCHAR(300), phone VARCHAR(80), company VARCHAR(240),
    industry VARCHAR(160), tags TEXT, lifecycle VARCHAR(32) NOT NULL DEFAULT 'new',
    intent_score INT NOT NULL DEFAULT 30, consent_status VARCHAR(32) NOT NULL DEFAULT 'unknown',
    owner_user_id BIGINT, source VARCHAR(160), last_contact_at TIMESTAMPTZ, next_followup_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (tenant_id, platform, external_id)
);
CREATE INDEX IF NOT EXISTS idx_private_customer_tenant_stage ON private_customer (tenant_id, lifecycle, intent_score DESC);

CREATE TABLE IF NOT EXISTS private_conversation (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, customer_id BIGINT NOT NULL,
    platform VARCHAR(32) NOT NULL, platform_account VARCHAR(200), status VARCHAR(32) NOT NULL DEFAULT 'open',
    ai_employee_id BIGINT, assigned_user_id BIGINT, unread_count INT NOT NULL DEFAULT 0,
    summary TEXT, risk_level VARCHAR(24) NOT NULL DEFAULT 'normal', last_message_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_private_conversation_tenant_time ON private_conversation (tenant_id, last_message_at DESC);

CREATE TABLE IF NOT EXISTS private_message (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, conversation_id BIGINT NOT NULL,
    direction VARCHAR(16) NOT NULL, sender_type VARCHAR(24) NOT NULL, content TEXT NOT NULL,
    ai_generated BOOLEAN NOT NULL DEFAULT FALSE, approval_status VARCHAR(24) NOT NULL DEFAULT 'approved',
    delivery_status VARCHAR(24) NOT NULL DEFAULT 'received', external_message_id VARCHAR(300),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_private_message_conversation ON private_message (tenant_id, conversation_id, created_at);

CREATE TABLE IF NOT EXISTS private_followup_task (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, customer_id BIGINT NOT NULL,
    conversation_id BIGINT, title VARCHAR(240) NOT NULL, due_at TIMESTAMPTZ NOT NULL,
    priority VARCHAR(24) NOT NULL DEFAULT 'medium', status VARCHAR(24) NOT NULL DEFAULT 'pending',
    assigned_user_id BIGINT, reason TEXT, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_private_followup_due ON private_followup_task (tenant_id, status, due_at);

CREATE TABLE IF NOT EXISTS private_marketing_campaign (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, name VARCHAR(200) NOT NULL,
    channel VARCHAR(32) NOT NULL, audience_filter TEXT, content TEXT NOT NULL,
    scheduled_at TIMESTAMPTZ, status VARCHAR(24) NOT NULL DEFAULT 'draft',
    recipient_count INT NOT NULL DEFAULT 0, sent_count INT NOT NULL DEFAULT 0,
    created_by BIGINT, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS private_moment_plan (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, topic VARCHAR(200) NOT NULL,
    content TEXT NOT NULL, media_urls TEXT, scheduled_at TIMESTAMPTZ,
    status VARCHAR(24) NOT NULL DEFAULT 'draft', execution_mode VARCHAR(24) NOT NULL DEFAULT 'manual_confirm',
    created_by BIGINT, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS enterprise_prospect (
    id BIGSERIAL PRIMARY KEY, tenant_id BIGINT NOT NULL, company_name VARCHAR(300) NOT NULL,
    industry VARCHAR(160), region VARCHAR(160), company_size VARCHAR(80), contact_name VARCHAR(160),
    public_contact VARCHAR(300), source_name VARCHAR(160), source_url VARCHAR(1000),
    demand_signal TEXT, match_score INT NOT NULL DEFAULT 50, status VARCHAR(32) NOT NULL DEFAULT 'new',
    assigned_user_id BIGINT, last_contact_at TIMESTAMPTZ, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_enterprise_prospect_filter ON enterprise_prospect (tenant_id, industry, region, match_score DESC);
