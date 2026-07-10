-- 内容生成模板与品牌语音字段
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS template_id VARCHAR(64);
ALTER TABLE brand_profile ADD COLUMN IF NOT EXISTS brand_voice TEXT;
