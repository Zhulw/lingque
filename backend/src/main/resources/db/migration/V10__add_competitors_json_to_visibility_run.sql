-- Add competitor snapshot to each AI visibility run
-- 每次检测任务保存创建时的竞品列表，避免后续竞品库变化影响历史报告

ALTER TABLE visibility_run
    ADD COLUMN IF NOT EXISTS competitors_json TEXT NOT NULL DEFAULT '[]';
