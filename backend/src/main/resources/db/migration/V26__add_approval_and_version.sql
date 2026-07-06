CREATE TABLE IF NOT EXISTS article_approval_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    approver_id BIGINT,
    approver_name VARCHAR(120),
    action VARCHAR(40) NOT NULL,
    comment TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_approval_article
    ON article_approval_record (tenant_id, article_id, created_at DESC);

CREATE TABLE IF NOT EXISTS article_version (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    version_number INT NOT NULL,
    title VARCHAR(500),
    summary TEXT,
    content TEXT,
    tags TEXT,
    keywords TEXT,
    status VARCHAR(40),
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_version_article
    ON article_version (tenant_id, article_id, version_number DESC);
