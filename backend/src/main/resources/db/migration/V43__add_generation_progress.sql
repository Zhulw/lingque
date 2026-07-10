-- 扩展 AI 生成记录：实时进度与阶段
ALTER TABLE ai_generation_record
    ADD COLUMN IF NOT EXISTS progress INT,
    ADD COLUMN IF NOT EXISTS progress_stage VARCHAR(64);

CREATE INDEX IF NOT EXISTS idx_ai_generation_record_progress
    ON ai_generation_record (tenant_id, progress_stage, progress);
