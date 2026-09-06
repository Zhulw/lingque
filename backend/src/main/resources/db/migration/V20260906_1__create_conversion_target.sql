-- Tenant-owned conversion goals used by GEO content generation.
-- Brand targets define canonical brand mentions; action targets define approved CTA destinations.

CREATE TABLE IF NOT EXISTS conversion_target (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    target_type VARCHAR(20) NOT NULL,
    name VARCHAR(120) NOT NULL,
    target_value VARCHAR(500) NOT NULL,
    aliases_json TEXT NOT NULL DEFAULT '[]',
    action_type VARCHAR(40),
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'active',
    priority INT NOT NULL DEFAULT 3,
    created_by BIGINT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_conversion_target_type CHECK (target_type IN ('brand', 'action')),
    CONSTRAINT ck_conversion_target_status CHECK (status IN ('active', 'inactive')),
    CONSTRAINT ck_conversion_target_priority CHECK (priority BETWEEN 1 AND 5)
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_conversion_target_name
    ON conversion_target (tenant_id, target_type, lower(name))
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_conversion_target_tenant_status
    ON conversion_target (tenant_id, deleted, target_type, status, priority, updated_at DESC);
