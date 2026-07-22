-- 修复 automation 表缺少 is_active 字段的问题
ALTER TABLE automation ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT true;

-- 添加索引
CREATE INDEX IF NOT EXISTS idx_automation_is_active ON automation(is_active);
