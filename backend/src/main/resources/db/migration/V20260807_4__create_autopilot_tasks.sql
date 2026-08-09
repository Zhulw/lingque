-- 运营智能体任务：自动扫描生成优化任务，支持确认/执行闭环与执行记录
CREATE TABLE IF NOT EXISTS autopilot_task (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    source VARCHAR(32) NOT NULL DEFAULT 'AUTO_SCAN',
    category VARCHAR(32) NOT NULL,
    priority VARCHAR(16) NOT NULL DEFAULT 'medium',
    title VARCHAR(200) NOT NULL,
    description TEXT,
    action_type VARCHAR(32),
    action_params TEXT,
    action_url VARCHAR(500),
    status VARCHAR(32) NOT NULL DEFAULT 'pending',
    score INT DEFAULT 0,
    created_by BIGINT,
    executed_at TIMESTAMPTZ,
    executed_by BIGINT,
    result_summary TEXT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_autopilot_task_tenant
    ON autopilot_task (tenant_id, deleted, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_autopilot_task_title
    ON autopilot_task (tenant_id, deleted, title);
