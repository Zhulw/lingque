-- 自动优化引擎：优化任务表
CREATE TABLE IF NOT EXISTS optimizer_task (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT,
    name VARCHAR(200) NOT NULL,
    brand_name VARCHAR(120) NOT NULL,
    industry VARCHAR(160),
    target_keywords TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    overall_score NUMERIC(8,2),
    suggestion_count INT NOT NULL DEFAULT 0,
    high_priority_count INT NOT NULL DEFAULT 0,
    visibility_run_id BIGINT,
    error_message TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_optimizer_task_tenant_id ON optimizer_task(tenant_id);
CREATE INDEX IF NOT EXISTS idx_optimizer_task_status ON optimizer_task(status);
CREATE INDEX IF NOT EXISTS idx_optimizer_task_deleted ON optimizer_task(deleted);

-- 自动优化引擎：优化建议表
CREATE TABLE IF NOT EXISTS optimizer_suggestion (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    category VARCHAR(64) NOT NULL,
    priority VARCHAR(32) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    action TEXT,
    impact_score NUMERIC(5,2),
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_optimizer_suggestion_task_id ON optimizer_suggestion(task_id);
CREATE INDEX IF NOT EXISTS idx_optimizer_suggestion_priority ON optimizer_suggestion(priority);
CREATE INDEX IF NOT EXISTS idx_optimizer_suggestion_status ON optimizer_suggestion(status);
CREATE INDEX IF NOT EXISTS idx_optimizer_suggestion_deleted ON optimizer_suggestion(deleted);

-- AI 收录抓取：抓取任务表
CREATE TABLE IF NOT EXISTS crawler_task (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT,
    name VARCHAR(200) NOT NULL,
    brand_name VARCHAR(120) NOT NULL,
    brand_domain VARCHAR(255),
    questions_json TEXT NOT NULL,
    providers_json TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    total_queries INT NOT NULL DEFAULT 0,
    indexed_count INT NOT NULL DEFAULT 0,
    not_indexed_count INT NOT NULL DEFAULT 0,
    coverage_rate NUMERIC(8,2),
    error_message TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_crawler_task_tenant_id ON crawler_task(tenant_id);
CREATE INDEX IF NOT EXISTS idx_crawler_task_status ON crawler_task(status);
CREATE INDEX IF NOT EXISTS idx_crawler_task_deleted ON crawler_task(deleted);

-- AI 收录抓取：抓取结果表
CREATE TABLE IF NOT EXISTS crawler_result (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    task_id BIGINT NOT NULL,
    provider VARCHAR(64) NOT NULL,
    model VARCHAR(120),
    question TEXT NOT NULL,
    answer TEXT,
    brand_mentioned BOOLEAN NOT NULL DEFAULT FALSE,
    mention_count INT NOT NULL DEFAULT 0,
    rank_position INT,
    answer_length INT,
    duration_ms BIGINT,
    status VARCHAR(32) NOT NULL DEFAULT 'SUCCESS',
    error_message TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_crawler_result_task_id ON crawler_result(task_id);
CREATE INDEX IF NOT EXISTS idx_crawler_result_mentioned ON crawler_result(brand_mentioned);
CREATE INDEX IF NOT EXISTS idx_crawler_result_provider ON crawler_result(provider);
CREATE INDEX IF NOT EXISTS idx_crawler_result_deleted ON crawler_result(deleted);
