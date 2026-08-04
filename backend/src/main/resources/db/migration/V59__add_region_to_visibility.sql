-- AI 可见度：新增地区维度，支持按地区/模型角色分群分析
ALTER TABLE visibility_run ADD COLUMN IF NOT EXISTS region VARCHAR(64);
ALTER TABLE visibility_job ADD COLUMN IF NOT EXISTS region VARCHAR(64);
ALTER TABLE visibility_response ADD COLUMN IF NOT EXISTS region VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_visibility_job_region
    ON visibility_job (tenant_id, region);

CREATE INDEX IF NOT EXISTS idx_visibility_response_region
    ON visibility_response (tenant_id, region);
