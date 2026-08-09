-- 额度使用预警记录表：记录每个租户各资源类型已触发的预警等级（70/85/95），
-- 避免同一等级反复通知。额度重置后应清理旧记录以便下周期重新预警。

CREATE TABLE IF NOT EXISTS quota_warning_record (
    id              BIGINT PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    resource_type   VARCHAR(64) NOT NULL,
    warning_level   INT NOT NULL,
    sent_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted         SMALLINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_quota_warning UNIQUE (tenant_id, resource_type, warning_level)
);

CREATE INDEX IF NOT EXISTS idx_quota_warning_tenant ON quota_warning_record (tenant_id);
CREATE INDEX IF NOT EXISTS idx_quota_warning_type ON quota_warning_record (resource_type);
