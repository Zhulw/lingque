CREATE TABLE IF NOT EXISTS notification_setting (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    visibility_change BOOLEAN DEFAULT true,
    competitor_replace BOOLEAN DEFAULT true,
    alert_threshold DECIMAL(5,2) DEFAULT 10.00,
    email_notification BOOLEAN DEFAULT false,
    webhook_url VARCHAR(500),
    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
    deleted INTEGER DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_notification_setting_tenant ON notification_setting(tenant_id) WHERE deleted = 0;
