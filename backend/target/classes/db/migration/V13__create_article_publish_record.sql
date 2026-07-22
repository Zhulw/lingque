CREATE TABLE IF NOT EXISTS article_publish_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    channel VARCHAR(40) NOT NULL,
    channel_name VARCHAR(80) NOT NULL,
    publish_status VARCHAR(30) NOT NULL,
    public_path VARCHAR(500),
    public_url VARCHAR(500),
    error_message TEXT,
    published_at TIMESTAMPTZ,
    created_by BIGINT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_publish_record_tenant
    ON article_publish_record (tenant_id, deleted, publish_status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_article_publish_record_article
    ON article_publish_record (article_id, deleted, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_article_publish_record_channel
    ON article_publish_record (tenant_id, channel, publish_status);
