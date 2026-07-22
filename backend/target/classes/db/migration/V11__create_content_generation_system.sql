-- Lingque GEO content generation system
-- 内容生产中枢：AI 生成记录、上下文快照、质量检查，并增强 article 生命周期字段

CREATE TABLE IF NOT EXISTS ai_generation_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT,

    provider VARCHAR(64) NOT NULL DEFAULT 'deepseek',
    model VARCHAR(128),

    scene VARCHAR(64) NOT NULL DEFAULT 'GEO_ARTICLE',
    content_type VARCHAR(64) NOT NULL DEFAULT 'ARTICLE',
    source_type VARCHAR(64) NOT NULL DEFAULT 'manual',
    source_id BIGINT,
    brand_profile_id BIGINT,

    prompt TEXT NOT NULL,
    system_prompt TEXT,
    user_prompt TEXT,
    context_json TEXT,
    options_json TEXT,

    result_title VARCHAR(512),
    result_summary TEXT,
    result_content TEXT,
    outline_json TEXT,
    faq_json TEXT,
    cta TEXT,
    keywords_json TEXT,
    tags_json TEXT,
    quality_json TEXT,

    tokens_used BIGINT,
    duration_ms BIGINT,

    status VARCHAR(32) NOT NULL DEFAULT 'running',
    error_message TEXT,

    article_id BIGINT,

    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS provider VARCHAR(64) NOT NULL DEFAULT 'deepseek';
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS model VARCHAR(128);
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS scene VARCHAR(64) NOT NULL DEFAULT 'GEO_ARTICLE';
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS content_type VARCHAR(64) NOT NULL DEFAULT 'ARTICLE';
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS source_type VARCHAR(64) NOT NULL DEFAULT 'manual';
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS source_id BIGINT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS brand_profile_id BIGINT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS system_prompt TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS user_prompt TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS context_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS options_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS outline_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS faq_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS cta TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS keywords_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS tags_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS quality_json TEXT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS tokens_used BIGINT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS duration_ms BIGINT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS article_id BIGINT;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS deleted INT NOT NULL DEFAULT 0;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE ai_generation_record ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

CREATE INDEX IF NOT EXISTS idx_ai_generation_record_tenant_created
    ON ai_generation_record (tenant_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_ai_generation_record_provider
    ON ai_generation_record (tenant_id, provider, model);

CREATE INDEX IF NOT EXISTS idx_ai_generation_record_source
    ON ai_generation_record (tenant_id, source_type, source_id);

CREATE INDEX IF NOT EXISTS idx_ai_generation_record_article
    ON ai_generation_record (article_id);


CREATE TABLE IF NOT EXISTS content_source_snapshot (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    generation_record_id BIGINT NOT NULL,

    brand_snapshot_json TEXT,
    keyword_snapshot_json TEXT,
    visibility_risk_snapshot_json TEXT,
    manual_context TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_content_source_snapshot_record
    ON content_source_snapshot (generation_record_id);

CREATE INDEX IF NOT EXISTS idx_content_source_snapshot_tenant
    ON content_source_snapshot (tenant_id, created_at DESC);


CREATE TABLE IF NOT EXISTS content_quality_check (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    article_id BIGINT,
    generation_record_id BIGINT,

    brand_consistency_score NUMERIC(8,2),
    keyword_coverage_score NUMERIC(8,2),
    structure_score NUMERIC(8,2),
    geo_relevance_score NUMERIC(8,2),
    risk_score NUMERIC(8,2),
    overall_score NUMERIC(8,2),

    issues_json TEXT,
    suggestions_json TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_content_quality_check_article
    ON content_quality_check (article_id);

CREATE INDEX IF NOT EXISTS idx_content_quality_check_generation
    ON content_quality_check (generation_record_id);

CREATE INDEX IF NOT EXISTS idx_content_quality_check_tenant
    ON content_quality_check (tenant_id, created_at DESC);


-- 增强现有 article 表，使内容工坊具备来源、审核、发布、回测生命周期
ALTER TABLE article ADD COLUMN IF NOT EXISTS content_type VARCHAR(64) NOT NULL DEFAULT 'ARTICLE';
ALTER TABLE article ADD COLUMN IF NOT EXISTS source_type VARCHAR(64) NOT NULL DEFAULT 'manual';
ALTER TABLE article ADD COLUMN IF NOT EXISTS source_id BIGINT;
ALTER TABLE article ADD COLUMN IF NOT EXISTS generation_record_id BIGINT;

ALTER TABLE article ADD COLUMN IF NOT EXISTS review_status VARCHAR(32) NOT NULL DEFAULT 'not_submitted';
ALTER TABLE article ADD COLUMN IF NOT EXISTS publish_status VARCHAR(32) NOT NULL DEFAULT 'unpublished';
ALTER TABLE article ADD COLUMN IF NOT EXISTS visibility_recheck_status VARCHAR(32) NOT NULL DEFAULT 'not_checked';

ALTER TABLE article ADD COLUMN IF NOT EXISTS quality_score NUMERIC(8,2);
ALTER TABLE article ADD COLUMN IF NOT EXISTS review_score NUMERIC(8,2);
ALTER TABLE article ADD COLUMN IF NOT EXISTS published_platform_count INT NOT NULL DEFAULT 0;

CREATE INDEX IF NOT EXISTS idx_article_generation_record
    ON article (generation_record_id);

CREATE INDEX IF NOT EXISTS idx_article_source
    ON article (tenant_id, source_type, source_id);

CREATE INDEX IF NOT EXISTS idx_article_review_status
    ON article (tenant_id, review_status);

CREATE INDEX IF NOT EXISTS idx_article_publish_status
    ON article (tenant_id, publish_status);

CREATE INDEX IF NOT EXISTS idx_article_visibility_recheck
    ON article (tenant_id, visibility_recheck_status);
