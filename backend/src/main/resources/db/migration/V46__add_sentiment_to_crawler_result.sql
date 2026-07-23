ALTER TABLE crawler_result
ADD COLUMN sentiment_type VARCHAR(20) DEFAULT 'NEUTRAL',
ADD COLUMN is_core_recommendation BOOLEAN DEFAULT FALSE;

COMMENT ON COLUMN crawler_result.sentiment_type IS '情感倾向 (POSITIVE, NEUTRAL, NEGATIVE)';
COMMENT ON COLUMN crawler_result.is_core_recommendation IS '是否为核心推荐位';
