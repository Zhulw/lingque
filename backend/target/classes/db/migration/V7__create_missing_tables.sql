-- Create media_outlet table (was missing from database)
CREATE TABLE IF NOT EXISTS media_outlet (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    category VARCHAR(32) NOT NULL,
    region VARCHAR(64),
    tags TEXT,
    platforms TEXT,
    price NUMERIC(10, 2) NOT NULL DEFAULT 0,
    delivery_time VARCHAR(64),
    notes TEXT,
    is_available BOOLEAN NOT NULL DEFAULT true,
    supports_url BOOLEAN NOT NULL DEFAULT false,
    supports_contact BOOLEAN NOT NULL DEFAULT false,
    supports_image BOOLEAN NOT NULL DEFAULT false,
    is_self_media BOOLEAN NOT NULL DEFAULT false,
    supplier_code VARCHAR(32),
    description TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_media_outlet_category ON media_outlet(category);
CREATE INDEX IF NOT EXISTS idx_media_outlet_supplier_code ON media_outlet(supplier_code);
CREATE INDEX IF NOT EXISTS idx_media_outlet_deleted ON media_outlet(deleted);
CREATE INDEX IF NOT EXISTS idx_media_outlet_code ON media_outlet(code);

-- Create publishing_task table (was missing, only publishing_record exists)
CREATE TABLE IF NOT EXISTS publishing_task (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT,
    media_outlet_id BIGINT,
    status VARCHAR(32) NOT NULL DEFAULT 'READY',
    title VARCHAR(255),
    content TEXT,
    price NUMERIC(10, 2),
    publisher_id BIGINT,
    publish_url VARCHAR(255),
    error_message TEXT,
    supplier_order_id VARCHAR(128),
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_publishing_task_tenant_id ON publishing_task(tenant_id);
CREATE INDEX IF NOT EXISTS idx_publishing_task_article_id ON publishing_task(article_id);
CREATE INDEX IF NOT EXISTS idx_publishing_task_status ON publishing_task(status);
CREATE INDEX IF NOT EXISTS idx_publishing_task_deleted ON publishing_task(deleted);

-- Create monitoring_record table (was missing, only monitoring_result/task exist)
CREATE TABLE IF NOT EXISTS monitoring_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    platform VARCHAR(64) NOT NULL,
    mention_rate NUMERIC(5, 2),
    recommend_rate NUMERIC(5, 2),
    total_mentions INTEGER,
    positive_mentions INTEGER,
    negative_mentions INTEGER,
    neutral_mentions INTEGER,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_monitoring_record_tenant_id ON monitoring_record(tenant_id);
CREATE INDEX IF NOT EXISTS idx_monitoring_record_platform ON monitoring_record(platform);
CREATE INDEX IF NOT EXISTS idx_monitoring_record_recorded_at ON monitoring_record(recorded_at);
