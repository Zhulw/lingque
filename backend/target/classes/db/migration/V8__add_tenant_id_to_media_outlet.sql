-- 为 media_outlet 表添加 tenant_id 列（原 V3 迁移中遗漏）
ALTER TABLE media_outlet ADD COLUMN IF NOT EXISTS tenant_id BIGINT;
CREATE INDEX IF NOT EXISTS idx_media_outlet_tenant_id ON media_outlet(tenant_id);

-- 为 media_outlet 表添加 description 列（确保存在）
ALTER TABLE media_outlet ADD COLUMN IF NOT EXISTS description TEXT;
