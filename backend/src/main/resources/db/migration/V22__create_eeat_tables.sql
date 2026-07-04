-- E-E-A-T 评分：评估任务表
CREATE TABLE IF NOT EXISTS eeat_assessment (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT,
    name VARCHAR(200) NOT NULL,
    brand_name VARCHAR(120) NOT NULL,
    website_url VARCHAR(255),
    industry VARCHAR(160),
    content_summary TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    overall_score NUMERIC(8,2),
    experience_score NUMERIC(8,2),
    expertise_score NUMERIC(8,2),
    authority_score NUMERIC(8,2),
    trust_score NUMERIC(8,2),
    dimension_details TEXT,
    suggestion_count INT NOT NULL DEFAULT 0,
    high_priority_count INT NOT NULL DEFAULT 0,
    error_message TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_eeat_assessment_tenant_id ON eeat_assessment(tenant_id);
CREATE INDEX IF NOT EXISTS idx_eeat_assessment_status ON eeat_assessment(status);
CREATE INDEX IF NOT EXISTS idx_eeat_assessment_deleted ON eeat_assessment(deleted);

-- E-E-A-T 评分：改进建议表
CREATE TABLE IF NOT EXISTS eeat_suggestion (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    assessment_id BIGINT NOT NULL,
    dimension VARCHAR(32) NOT NULL,
    priority VARCHAR(32) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    action TEXT,
    impact_score NUMERIC(5,2),
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_eeat_suggestion_assessment_id ON eeat_suggestion(assessment_id);
CREATE INDEX IF NOT EXISTS idx_eeat_suggestion_dimension ON eeat_suggestion(dimension);
CREATE INDEX IF NOT EXISTS idx_eeat_suggestion_priority ON eeat_suggestion(priority);
CREATE INDEX IF NOT EXISTS idx_eeat_suggestion_status ON eeat_suggestion(status);
CREATE INDEX IF NOT EXISTS idx_eeat_suggestion_deleted ON eeat_suggestion(deleted);
