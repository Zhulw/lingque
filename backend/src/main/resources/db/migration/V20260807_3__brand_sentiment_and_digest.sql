-- 品牌情绪分析记录：对 AI 回答中提到品牌的文本做正/中/负情绪标注
CREATE TABLE IF NOT EXISTS brand_sentiment_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    run_id BIGINT NOT NULL,
    answer_id BIGINT,
    provider VARCHAR(64),
    question VARCHAR(500),
    sentiment VARCHAR(16) NOT NULL,
    score INT DEFAULT 0,
    excerpt VARCHAR(1200),
    analyzed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_brand_sentiment_tenant
    ON brand_sentiment_record (tenant_id, deleted, run_id);

CREATE INDEX IF NOT EXISTS idx_brand_sentiment_sentiment
    ON brand_sentiment_record (tenant_id, deleted, sentiment);

-- 通知设置：每周摘要报告订阅
ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS weekly_digest_enabled BOOLEAN DEFAULT FALSE;
ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS last_digest_sent_at TIMESTAMPTZ;
