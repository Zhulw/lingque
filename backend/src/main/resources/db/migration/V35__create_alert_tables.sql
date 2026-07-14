-- V35: AI 实时预警系统
-- 预警规则表
CREATE TABLE IF NOT EXISTS alert_rule (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    alert_type VARCHAR(32) NOT NULL,
    threshold_value NUMERIC(10,4),
    threshold_operator VARCHAR(8) NOT NULL DEFAULT 'LT',
    target_competitor_id BIGINT,
    notify_channel VARCHAR(32) NOT NULL DEFAULT 'IN_APP',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    last_triggered_at TIMESTAMP,
    cooldown_minutes INTEGER NOT NULL DEFAULT 60,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_alert_rule_tenant ON alert_rule(tenant_id, is_active, deleted);

-- 预警事件表
CREATE TABLE IF NOT EXISTS alert_event (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    rule_id BIGINT NOT NULL,
    alert_type VARCHAR(32) NOT NULL,
    title VARCHAR(256) NOT NULL,
    content TEXT,
    severity VARCHAR(16) NOT NULL DEFAULT 'WARNING',
    metric_value NUMERIC(10,4),
    threshold_value NUMERIC(10,4),
    related_run_id BIGINT,
    related_competitor_id BIGINT,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    acknowledged_at TIMESTAMP,
    acknowledged_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_alert_event_tenant ON alert_event(tenant_id, status, created_at DESC);
