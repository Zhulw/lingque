CREATE TABLE IF NOT EXISTS customer_support_ticket (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    subject VARCHAR(160) NOT NULL,
    category VARCHAR(32) NOT NULL DEFAULT 'product',
    priority VARCHAR(16) NOT NULL DEFAULT 'normal',
    description TEXT NOT NULL,
    page_url VARCHAR(500),
    status VARCHAR(24) NOT NULL DEFAULT 'open',
    service_reply TEXT,
    replied_by BIGINT,
    replied_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_customer_support_ticket_tenant_status
    ON customer_support_ticket (tenant_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_customer_support_ticket_status_priority
    ON customer_support_ticket (status, priority, created_at ASC);
