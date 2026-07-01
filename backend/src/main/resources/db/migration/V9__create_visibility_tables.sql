-- AI Visibility Monitoring module
-- 灵雀 GEO：AI 可见度监测正式模块表结构

CREATE TABLE visibility_run (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    name VARCHAR(160) NOT NULL,
    brand_name VARCHAR(120) NOT NULL,
    brand_aliases_json TEXT,
    brand_domain VARCHAR(255),

    industry VARCHAR(160),
    target_customer VARCHAR(255),
    keywords_json TEXT,
    providers_json TEXT NOT NULL,

    status VARCHAR(32) NOT NULL DEFAULT 'pending',
    total_jobs INT NOT NULL DEFAULT 0,
    completed_jobs INT NOT NULL DEFAULT 0,
    failed_jobs INT NOT NULL DEFAULT 0,

    brand_mention_rate NUMERIC(8,4),
    recommend_rate NUMERIC(8,4),
    first_place_rate NUMERIC(8,4),
    competitor_pressure_rate NUMERIC(8,4),
    source_coverage_rate NUMERIC(8,4),
    model_coverage_rate NUMERIC(8,4),
    visibility_score NUMERIC(8,2),

    top_competitor VARCHAR(120),
    error_message TEXT,

    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_run_tenant_status
    ON visibility_run (tenant_id, status);

CREATE INDEX idx_visibility_run_tenant_created
    ON visibility_run (tenant_id, created_at DESC);

CREATE INDEX idx_visibility_run_brand
    ON visibility_run (tenant_id, brand_name);


CREATE TABLE visibility_prompt (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    topic VARCHAR(120),
    prompt_text TEXT NOT NULL,
    intent_type VARCHAR(64),

    is_generated BOOLEAN NOT NULL DEFAULT FALSE,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    used_count INT NOT NULL DEFAULT 0,

    last_run_id BIGINT,
    last_visibility_score NUMERIC(8,2),
    last_brand_mentioned BOOLEAN,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_prompt_tenant_enabled
    ON visibility_prompt (tenant_id, is_enabled);

CREATE INDEX idx_visibility_prompt_tenant_topic
    ON visibility_prompt (tenant_id, topic);

CREATE INDEX idx_visibility_prompt_tenant_created
    ON visibility_prompt (tenant_id, created_at DESC);


CREATE TABLE visibility_job (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    run_id BIGINT NOT NULL,
    prompt_id BIGINT,
    provider VARCHAR(64) NOT NULL,
    model VARCHAR(120) NOT NULL,
    question TEXT NOT NULL,

    status VARCHAR(32) NOT NULL DEFAULT 'pending',
    attempt_count INT NOT NULL DEFAULT 0,
    max_retries INT NOT NULL DEFAULT 2,

    response_id BIGINT,
    error_message TEXT,

    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_job_run_status
    ON visibility_job (run_id, status);

CREATE INDEX idx_visibility_job_tenant_status
    ON visibility_job (tenant_id, status);

CREATE INDEX idx_visibility_job_provider
    ON visibility_job (tenant_id, provider, model);


CREATE TABLE visibility_response (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    run_id BIGINT NOT NULL,
    job_id BIGINT,
    prompt_id BIGINT,

    provider VARCHAR(64) NOT NULL,
    model VARCHAR(120) NOT NULL,
    question TEXT NOT NULL,
    answer TEXT,

    brand_mentioned BOOLEAN NOT NULL DEFAULT FALSE,
    recommended BOOLEAN NOT NULL DEFAULT FALSE,
    mention_count INT NOT NULL DEFAULT 0,
    rank_position INT,
    brand_first_position INT,

    visibility_score NUMERIC(8,2),
    summary TEXT,

    answer_length INT,
    duration_ms BIGINT,

    raw_json TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'success',
    error_message TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_response_run
    ON visibility_response (run_id);

CREATE INDEX idx_visibility_response_tenant_created
    ON visibility_response (tenant_id, created_at DESC);

CREATE INDEX idx_visibility_response_provider
    ON visibility_response (tenant_id, provider, model);

CREATE INDEX idx_visibility_response_brand
    ON visibility_response (tenant_id, brand_mentioned, recommended);


CREATE TABLE visibility_competitor (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    name VARCHAR(120) NOT NULL,
    aliases_json TEXT,
    domain VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_competitor_tenant_active
    ON visibility_competitor (tenant_id, is_active);

CREATE INDEX idx_visibility_competitor_name
    ON visibility_competitor (tenant_id, name);


CREATE TABLE visibility_competitor_mention (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    run_id BIGINT NOT NULL,
    response_id BIGINT NOT NULL,
    competitor_id BIGINT,
    competitor_name VARCHAR(120) NOT NULL,

    mention_count INT NOT NULL DEFAULT 1,
    first_position INT,
    before_brand BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_competitor_mention_run
    ON visibility_competitor_mention (run_id);

CREATE INDEX idx_visibility_competitor_mention_response
    ON visibility_competitor_mention (response_id);

CREATE INDEX idx_visibility_competitor_mention_name
    ON visibility_competitor_mention (tenant_id, competitor_name);


CREATE TABLE visibility_source (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    run_id BIGINT NOT NULL,
    response_id BIGINT,

    source_url TEXT,
    normalized_url TEXT,
    domain VARCHAR(255),

    is_owned BOOLEAN NOT NULL DEFAULT FALSE,
    source_type VARCHAR(64),

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_source_run
    ON visibility_source (run_id);

CREATE INDEX idx_visibility_source_domain
    ON visibility_source (tenant_id, domain);

CREATE INDEX idx_visibility_source_owned
    ON visibility_source (tenant_id, is_owned);


CREATE TABLE visibility_api_usage (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    run_id BIGINT,
    response_id BIGINT,

    provider VARCHAR(64) NOT NULL,
    model VARCHAR(120) NOT NULL,

    prompt_tokens INT,
    completion_tokens INT,
    total_tokens INT,
    estimated_cost NUMERIC(12,6),

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_api_usage_run
    ON visibility_api_usage (run_id);

CREATE INDEX idx_visibility_api_usage_provider
    ON visibility_api_usage (tenant_id, provider, model);

CREATE INDEX idx_visibility_api_usage_created
    ON visibility_api_usage (tenant_id, created_at DESC);


CREATE TABLE visibility_recommendation (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    run_id BIGINT NOT NULL,

    type VARCHAR(64) NOT NULL,
    severity VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    content TEXT NOT NULL,
    evidence_json TEXT,

    status VARCHAR(32) NOT NULL DEFAULT 'open',

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_recommendation_run
    ON visibility_recommendation (run_id);

CREATE INDEX idx_visibility_recommendation_status
    ON visibility_recommendation (tenant_id, status);

CREATE INDEX idx_visibility_recommendation_severity
    ON visibility_recommendation (tenant_id, severity);


CREATE TABLE visibility_provider_config (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,

    provider VARCHAR(64) NOT NULL,
    model VARCHAR(120) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,

    base_url VARCHAR(255),
    api_key_status VARCHAR(32) NOT NULL DEFAULT 'not_configured',
    api_key_masked VARCHAR(80),

    timeout_seconds INT NOT NULL DEFAULT 60,
    max_retries INT NOT NULL DEFAULT 2,
    daily_limit INT,
    concurrency_limit INT NOT NULL DEFAULT 1,

    last_verified_at TIMESTAMP,
    last_error_message TEXT,

    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);

CREATE INDEX idx_visibility_provider_config_tenant
    ON visibility_provider_config (tenant_id, enabled);

CREATE INDEX idx_visibility_provider_config_provider
    ON visibility_provider_config (tenant_id, provider, model);

