-- 内容生成失败/取消后自动返还额度的一次性标记，防止重复返还
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS quota_refunded SMALLINT NOT NULL DEFAULT 0;
