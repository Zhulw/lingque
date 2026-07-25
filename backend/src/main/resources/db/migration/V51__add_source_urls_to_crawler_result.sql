ALTER TABLE crawler_result ADD COLUMN IF NOT EXISTS source_urls TEXT;
ALTER TABLE crawler_result ADD COLUMN IF NOT EXISTS sentiment_type VARCHAR(20) DEFAULT 'NEUTRAL';
ALTER TABLE crawler_result ADD COLUMN IF NOT EXISTS is_core_recommendation BOOLEAN DEFAULT false;
