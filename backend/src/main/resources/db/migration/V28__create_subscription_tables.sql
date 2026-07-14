CREATE TABLE IF NOT EXISTS subscription_plan (
    id BIGINT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    short_name VARCHAR(32) NOT NULL,
    description TEXT,
    price NUMERIC(10, 2) NOT NULL DEFAULT 0,
    billing_cycle VARCHAR(32) NOT NULL DEFAULT 'MONTHLY',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    ai_visibility_check_quota BIGINT NOT NULL DEFAULT 0,
    article_generate_quota BIGINT NOT NULL DEFAULT 0,
    crawler_task_quota BIGINT NOT NULL DEFAULT 0,
    eeat_assessment_quota BIGINT NOT NULL DEFAULT 0,
    content_optimizer_quota BIGINT NOT NULL DEFAULT 0,
    brand_knowledge_asset_quota BIGINT NOT NULL DEFAULT 0,
    media_storage_quota_mb BIGINT NOT NULL DEFAULT 0,
    max_users INT NOT NULL DEFAULT 5,
    api_request_quota BIGINT NOT NULL DEFAULT 0,
    priority INT NOT NULL DEFAULT 0,
    features TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_subscription_plan_status ON subscription_plan(status);
CREATE INDEX IF NOT EXISTS idx_subscription_plan_deleted ON subscription_plan(deleted);
CREATE INDEX IF NOT EXISTS idx_subscription_plan_priority ON subscription_plan(priority);

CREATE TABLE IF NOT EXISTS tenant_subscription (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    plan_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    start_date TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    end_date TIMESTAMPTZ,
    auto_renew BOOLEAN NOT NULL DEFAULT true,
    billing_period VARCHAR(32) NOT NULL DEFAULT 'MONTHLY',
    total_amount NUMERIC(15, 2) NOT NULL DEFAULT 0,
    paid_amount NUMERIC(15, 2) NOT NULL DEFAULT 0,
    invoice_info TEXT,
    remark TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_tenant_subscription_tenant UNIQUE(tenant_id)
);

CREATE INDEX IF NOT EXISTS idx_tenant_subscription_tenant_id ON tenant_subscription(tenant_id);
CREATE INDEX IF NOT EXISTS idx_tenant_subscription_plan_id ON tenant_subscription(plan_id);
CREATE INDEX IF NOT EXISTS idx_tenant_subscription_status ON tenant_subscription(status);
CREATE INDEX IF NOT EXISTS idx_tenant_subscription_deleted ON tenant_subscription(deleted);

CREATE TABLE IF NOT EXISTS usage_quota (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    resource_type VARCHAR(64) NOT NULL,
    used BIGINT NOT NULL DEFAULT 0,
    quota_limit BIGINT NOT NULL DEFAULT 0,
    reset_period VARCHAR(32) NOT NULL DEFAULT 'MONTHLY',
    last_reset_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    next_reset_at TIMESTAMPTZ,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_usage_quota_tenant_resource UNIQUE(tenant_id, resource_type)
);

CREATE INDEX IF NOT EXISTS idx_usage_quota_tenant_id ON usage_quota(tenant_id);
CREATE INDEX IF NOT EXISTS idx_usage_quota_resource_type ON usage_quota(resource_type);
CREATE INDEX IF NOT EXISTS idx_usage_quota_deleted ON usage_quota(deleted);

INSERT INTO subscription_plan (id, name, short_name, description, price, billing_cycle, status, 
    ai_visibility_check_quota, article_generate_quota, crawler_task_quota, 
    eeat_assessment_quota, content_optimizer_quota, brand_knowledge_asset_quota, 
    media_storage_quota_mb, max_users, api_request_quota, priority, features) 
VALUES 
(1, '免费版', 'FREE', '适合个人开发者和小型团队试用', 0, 'MONTHLY', 'ACTIVE', 
    10, 5, 5, 5, 3, 20, 500, 2, 1000, 0, 'AI可见度检测,文章生成,爬虫抓取,E-E-A-T评分,内容优化建议,品牌知识库,媒体资源库'),
(2, '专业版', 'PRO', '适合成长型企业和营销团队', 999, 'MONTHLY', 'ACTIVE', 
    100, 50, 50, 50, 30, 200, 5000, 10, 50000, 1, 'AI可见度检测(100次/月),文章生成(50篇/月),爬虫抓取(50次/月),E-E-A-T评分(50次/月),内容优化建议(30次/月),品牌知识库(200条),媒体资源库(5GB),API调用(5万次/月),团队协作(10人)'),
(3, '企业版', 'ENTERPRISE', '适合大型企业和集团客户', 2999, 'MONTHLY', 'ACTIVE', 
    1000, 500, 500, 500, 300, 2000, 50000, 50, 500000, 2, 'AI可见度检测(1000次/月),文章生成(500篇/月),爬虫抓取(500次/月),E-E-A-T评分(500次/月),内容优化建议(300次/月),品牌知识库(2000条),媒体资源库(50GB),API调用(50万次/月),团队协作(50人),专属客服,定制开发');
