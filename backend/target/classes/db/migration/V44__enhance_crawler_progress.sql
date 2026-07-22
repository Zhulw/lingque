-- 增强 AI 收录抓取任务：进度与已完成查询数
ALTER TABLE crawler_task
    ADD COLUMN IF NOT EXISTS completed_queries INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS progress          INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS progress_stage    VARCHAR(64);

-- 网页采集任务表（支持异步执行与进度追踪）
CREATE TABLE IF NOT EXISTS web_crawl_task (
    id              BIGINT PRIMARY KEY,
    tenant_id       BIGINT NOT NULL,
    user_id         BIGINT,
    brand_profile_id BIGINT,
    name            VARCHAR(200),
    urls_json       TEXT NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    total_urls      INT NOT NULL DEFAULT 0,
    completed_urls  INT NOT NULL DEFAULT 0,
    extracted_items INT NOT NULL DEFAULT 0,
    imported_items  INT NOT NULL DEFAULT 0,
    progress        INT NOT NULL DEFAULT 0,
    progress_stage  VARCHAR(64),
    result_json     TEXT,
    error_message   TEXT,
    deleted         SMALLINT NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_web_crawl_task_tenant_id ON web_crawl_task(tenant_id);
CREATE INDEX IF NOT EXISTS idx_web_crawl_task_status ON web_crawl_task(status);
