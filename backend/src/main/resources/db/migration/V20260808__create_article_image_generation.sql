CREATE TABLE IF NOT EXISTS article_image_task (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    source_task_id BIGINT,
    status VARCHAR(24) NOT NULL DEFAULT 'PLANNED',
    use_type VARCHAR(24) NOT NULL DEFAULT 'SECTION',
    platform VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    style VARCHAR(64) NOT NULL DEFAULT 'TRAVEL_PHOTO',
    size VARCHAR(20) NOT NULL DEFAULT '1024*1024',
    prompt TEXT NOT NULL,
    negative_prompt TEXT,
    alt_text VARCHAR(300),
    insert_after VARCHAR(300),
    provider VARCHAR(32) NOT NULL DEFAULT 'qwen',
    model VARCHAR(100),
    file_id BIGINT,
    image_url TEXT,
    ai_disclosure VARCHAR(100) NOT NULL DEFAULT 'AI生成·创意示意图',
    estimated_cost NUMERIC(12, 6) NOT NULL DEFAULT 0,
    duration_ms BIGINT,
    error_message VARCHAR(1000),
    metadata_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_image_task_tenant_article
    ON article_image_task(tenant_id, article_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_article_image_task_status
    ON article_image_task(status, created_at);

CREATE TABLE IF NOT EXISTS brand_image_template (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    style_prompt TEXT NOT NULL,
    negative_prompt TEXT,
    primary_color VARCHAR(20),
    platform VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_brand_image_template_tenant_name UNIQUE (tenant_id, name)
);

CREATE INDEX IF NOT EXISTS idx_brand_image_template_tenant
    ON brand_image_template(tenant_id, created_at DESC);

-- 为现有套餐增加独立生图额度。0 表示不限制，与现有额度语义保持一致。
INSERT INTO plan_quota (id, plan_id, resource_type, quota_limit, reset_period)
SELECT (extract(epoch FROM clock_timestamp()) * 1000000)::BIGINT + row_number() OVER (),
       sp.id, 'AI_IMAGE_GENERATE',
       CASE
           WHEN UPPER(COALESCE(sp.short_name, '')) = 'FREE' THEN 10
           WHEN UPPER(COALESCE(sp.short_name, '')) IN ('PRO', 'PROFESSIONAL') THEN 200
           ELSE 0
       END,
       'MONTHLY'
FROM subscription_plan sp
WHERE sp.deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM plan_quota pq
      WHERE pq.plan_id = sp.id AND pq.resource_type = 'AI_IMAGE_GENERATE' AND pq.deleted = 0
  );
