CREATE TABLE IF NOT EXISTS article_recheck_run (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    publish_record_id BIGINT,
    run_name VARCHAR(255),
    status VARCHAR(30) NOT NULL DEFAULT 'running',
    provider_scope TEXT,
    question_count INT NOT NULL DEFAULT 0,

    overall_score NUMERIC(6,2),
    brand_mention_rate NUMERIC(6,2),
    brand_accuracy_score NUMERIC(6,2),
    question_coverage_score NUMERIC(6,2),
    geo_citation_score NUMERIC(6,2),
    risk_score NUMERIC(6,2),

    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ,
    error_message TEXT,
    created_by BIGINT,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_recheck_run_tenant
    ON article_recheck_run (tenant_id, deleted, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_article_recheck_run_article
    ON article_recheck_run (article_id, deleted, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_article_recheck_run_publish_record
    ON article_recheck_run (publish_record_id, deleted);


CREATE TABLE IF NOT EXISTS article_recheck_result (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    run_id BIGINT NOT NULL,
    article_id BIGINT NOT NULL,
    question_id BIGINT,
    question_text TEXT NOT NULL,
    provider VARCHAR(40) NOT NULL,
    model VARCHAR(120),
    answer TEXT,

    brand_mentioned BOOLEAN DEFAULT FALSE,
    brand_recommended BOOLEAN DEFAULT FALSE,
    brand_accuracy_score NUMERIC(6,2),
    keyword_hits_json TEXT,
    topic_hits_json TEXT,
    risk_flags_json TEXT,
    score NUMERIC(6,2),
    summary TEXT,
    suggestion TEXT,
    duration_ms BIGINT,

    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_recheck_result_run
    ON article_recheck_result (run_id, deleted, created_at);

CREATE INDEX IF NOT EXISTS idx_article_recheck_result_article
    ON article_recheck_result (article_id, deleted, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_article_recheck_result_tenant
    ON article_recheck_result (tenant_id, deleted, provider);
