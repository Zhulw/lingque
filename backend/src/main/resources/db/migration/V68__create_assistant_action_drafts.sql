CREATE TABLE IF NOT EXISTS assistant_action_draft (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    created_by BIGINT NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT,
    parameters_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    permission_role VARCHAR(32) NOT NULL DEFAULT 'TENANT_MEMBER',
    status VARCHAR(24) NOT NULL DEFAULT 'pending',
    result_json JSONB,
    error_message TEXT,
    expires_at TIMESTAMPTZ NOT NULL DEFAULT NOW() + INTERVAL '30 minutes',
    executed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_assistant_action_tenant FOREIGN KEY (tenant_id) REFERENCES tenant(id) ON DELETE CASCADE,
    CONSTRAINT fk_assistant_action_user FOREIGN KEY (created_by) REFERENCES sys_user(id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_assistant_action_draft_owner
    ON assistant_action_draft (tenant_id, created_by, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_assistant_action_draft_expiry
    ON assistant_action_draft (status, expires_at);
