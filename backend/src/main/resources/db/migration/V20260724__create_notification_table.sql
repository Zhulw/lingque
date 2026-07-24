CREATE TABLE IF NOT EXISTS notification (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT,
    type VARCHAR(50) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    link VARCHAR(500),
    data JSONB,
    level VARCHAR(20) DEFAULT 'INFO',
    is_read INTEGER DEFAULT 0,
    read_at TIMESTAMP,
    related_type VARCHAR(50),
    related_id BIGINT,
    action_url VARCHAR(500),
    deleted INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_notification_tenant_id ON notification(tenant_id);
CREATE INDEX IF NOT EXISTS idx_notification_is_read ON notification(is_read);