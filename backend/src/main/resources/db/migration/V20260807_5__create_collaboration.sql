-- 团队协作：评论与 @ 成员通知 + 任务分配
CREATE TABLE IF NOT EXISTS collaboration_comment (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    target_type VARCHAR(32) NOT NULL,
    target_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    user_name VARCHAR(100),
    content TEXT NOT NULL,
    mention_user_ids TEXT,
    mention_names TEXT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_collab_comment_target
    ON collaboration_comment (tenant_id, target_type, target_id, deleted, created_at DESC);

CREATE TABLE IF NOT EXISTS collaboration_task (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    assignee_id BIGINT,
    assignee_name VARCHAR(100),
    assigner_id BIGINT,
    assigner_name VARCHAR(100),
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    due_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_collab_task_tenant
    ON collaboration_task (tenant_id, deleted, status, assignee_id);
