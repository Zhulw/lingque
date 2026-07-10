-- 套餐额度动态定义表：将 subscription_plan 中的硬编码配额字段抽取为行级定义，
-- 新增 AI 功能额度时无需再修改 subscription_plan 表结构。

CREATE TABLE IF NOT EXISTS plan_quota (
    id BIGINT PRIMARY KEY,
    plan_id BIGINT NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    quota_limit BIGINT NOT NULL DEFAULT 0,
    reset_period VARCHAR(32) NOT NULL DEFAULT 'MONTHLY',
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_plan_quota_plan_resource UNIQUE (plan_id, resource_type)
);

CREATE INDEX IF NOT EXISTS idx_plan_quota_plan_id ON plan_quota(plan_id);
CREATE INDEX IF NOT EXISTS idx_plan_quota_resource_type ON plan_quota(resource_type);
CREATE INDEX IF NOT EXISTS idx_plan_quota_deleted ON plan_quota(deleted);

-- 迁移现有套餐的硬编码额度到 plan_quota。
-- 使用 plan_id * 100 + 偏移量 作为 id，避免依赖 hibernate_sequence。
-- 仅当 plan_quota 中不存在对应记录时插入，避免重复运行脚本时产生冲突。
INSERT INTO plan_quota (id, plan_id, resource_type, quota_limit, reset_period)
SELECT
    sp.id * 100 + q.idx,
    sp.id,
    q.resource_type,
    q.quota_limit,
    'MONTHLY'
FROM subscription_plan sp
CROSS JOIN LATERAL (
    VALUES
        (1, 'AI_VISIBILITY_CHECK', sp.ai_visibility_check_quota),
        (2, 'ARTICLE_GENERATE', sp.article_generate_quota),
        (3, 'CRAWLER_TASK', sp.crawler_task_quota),
        (4, 'EEAT_ASSESSMENT', sp.eeat_assessment_quota),
        (5, 'CONTENT_OPTIMIZER', sp.content_optimizer_quota),
        (6, 'BRAND_KNOWLEDGE_ASSET', sp.brand_knowledge_asset_quota),
        (7, 'MEDIA_STORAGE', sp.media_storage_quota_mb),
        (8, 'API_REQUEST', sp.api_request_quota)
) AS q(idx, resource_type, quota_limit)
WHERE sp.deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM plan_quota pq
      WHERE pq.plan_id = sp.id AND pq.resource_type = q.resource_type AND pq.deleted = 0
  );
