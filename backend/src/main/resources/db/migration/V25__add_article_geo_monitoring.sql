ALTER TABLE article
    ADD COLUMN IF NOT EXISTS target_keywords TEXT,
    ADD COLUMN IF NOT EXISTS monitoring_topic VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_article_monitoring_topic
    ON article (tenant_id, monitoring_topic);

CREATE TABLE IF NOT EXISTS article_monitoring_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    platform VARCHAR(64),
    mention_rate NUMERIC(6,4),
    recommend_rate NUMERIC(6,4),
    total_mentions INT DEFAULT 0,
    positive_mentions INT DEFAULT 0,
    negative_mentions INT DEFAULT 0,
    neutral_mentions INT DEFAULT 0,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_monitoring_record_article
    ON article_monitoring_record (tenant_id, article_id, deleted, recorded_at DESC);

CREATE INDEX IF NOT EXISTS idx_article_monitoring_record_recorded
    ON article_monitoring_record (tenant_id, recorded_at DESC);
