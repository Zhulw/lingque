-- 创建关键词表
CREATE TABLE IF NOT EXISTS keyword (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    word VARCHAR(255) NOT NULL,
    category VARCHAR(128),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    search_volume BIGINT DEFAULT 0,
    competition NUMERIC(5, 2) DEFAULT 0,
    trend NUMERIC(5, 2) DEFAULT 0,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_keyword_tenant_id ON keyword(tenant_id);
CREATE INDEX IF NOT EXISTS idx_keyword_status ON keyword(status);
CREATE INDEX IF NOT EXISTS idx_keyword_deleted ON keyword(deleted);
CREATE INDEX IF NOT EXISTS idx_keyword_word ON keyword(word);

-- 文章关键词关联表
CREATE TABLE IF NOT EXISTS article_keyword (
    id BIGINT PRIMARY KEY,
    article_id BIGINT NOT NULL,
    keyword_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_article_keyword_article_id ON article_keyword(article_id);
CREATE INDEX IF NOT EXISTS idx_article_keyword_keyword_id ON article_keyword(keyword_id);
CREATE INDEX IF NOT EXISTS idx_article_keyword_tenant_id ON article_keyword(tenant_id);

-- 创建供应商表
CREATE TABLE IF NOT EXISTS supplier (
    id BIGINT PRIMARY KEY,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    type VARCHAR(32) NOT NULL,
    base_url VARCHAR(255),
    api_doc_url VARCHAR(255),
    api_key VARCHAR(255),
    api_secret VARCHAR(255),
    sign_type VARCHAR(32),
    health_path VARCHAR(255),
    media_list_path VARCHAR(255),
    order_create_path VARCHAR(255),
    order_status_path VARCHAR(255),
    priority INT DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT true,
    description TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_supplier_code ON supplier(code);
CREATE INDEX IF NOT EXISTS idx_supplier_status ON supplier(is_active);
CREATE INDEX IF NOT EXISTS idx_supplier_deleted ON supplier(deleted);

-- 创建站点配置表
CREATE TABLE IF NOT EXISTS site_config (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    domain VARCHAR(255),
    site_name VARCHAR(255),
    site_description TEXT,
    logo_url VARCHAR(255),
    favicon_url VARCHAR(255),
    seo_keywords TEXT,
    seo_description TEXT,
    social_links TEXT,
    contact_info TEXT,
    custom_css TEXT,
    custom_js TEXT,
    is_active BOOLEAN NOT NULL DEFAULT true,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_site_config_tenant_id ON site_config(tenant_id);
CREATE INDEX IF NOT EXISTS idx_site_config_deleted ON site_config(deleted);

-- 创建文件记录表
CREATE TABLE IF NOT EXISTS file_record (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    original_name VARCHAR(255),
    file_path VARCHAR(512) NOT NULL,
    file_url VARCHAR(512),
    file_size BIGINT,
    file_type VARCHAR(128),
    mime_type VARCHAR(128),
    storage_type VARCHAR(32) NOT NULL DEFAULT 'local',
    created_by BIGINT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_file_record_tenant_id ON file_record(tenant_id);
CREATE INDEX IF NOT EXISTS idx_file_record_deleted ON file_record(deleted);
CREATE INDEX IF NOT EXISTS idx_file_record_type ON file_record(file_type);

-- 创建自动化任务表
CREATE TABLE IF NOT EXISTS automation (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    trigger_type VARCHAR(32) NOT NULL,
    trigger_config TEXT,
    action_type VARCHAR(32) NOT NULL,
    action_config TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'INACTIVE',
    last_run_at TIMESTAMPTZ,
    next_run_at TIMESTAMPTZ,
    run_count BIGINT DEFAULT 0,
    success_count BIGINT DEFAULT 0,
    fail_count BIGINT DEFAULT 0,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_automation_tenant_id ON automation(tenant_id);
CREATE INDEX IF NOT EXISTS idx_automation_status ON automation(status);
CREATE INDEX IF NOT EXISTS idx_automation_deleted ON automation(deleted);

-- 创建自动化执行记录表
CREATE TABLE IF NOT EXISTS automation_run (
    id BIGINT PRIMARY KEY,
    automation_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL,
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ,
    duration BIGINT,
    result TEXT,
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_automation_run_automation_id ON automation_run(automation_id);
CREATE INDEX IF NOT EXISTS idx_automation_run_tenant_id ON automation_run(tenant_id);
CREATE INDEX IF NOT EXISTS idx_automation_run_status ON automation_run(status);

-- 创建钱包表
CREATE TABLE IF NOT EXISTS wallet (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    balance NUMERIC(15, 2) NOT NULL DEFAULT 0,
    frozen_balance NUMERIC(15, 2) NOT NULL DEFAULT 0,
    total_income NUMERIC(15, 2) NOT NULL DEFAULT 0,
    total_expense NUMERIC(15, 2) NOT NULL DEFAULT 0,
    currency VARCHAR(16) NOT NULL DEFAULT 'CNY',
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_wallet_tenant UNIQUE(tenant_id)
);

CREATE INDEX IF NOT EXISTS idx_wallet_tenant_id ON wallet(tenant_id);
CREATE INDEX IF NOT EXISTS idx_wallet_deleted ON wallet(deleted);

-- 创建交易记录表
CREATE TABLE IF NOT EXISTS transaction (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    wallet_id BIGINT NOT NULL,
    type VARCHAR(32) NOT NULL,
    amount NUMERIC(15, 2) NOT NULL,
    balance_before NUMERIC(15, 2) NOT NULL,
    balance_after NUMERIC(15, 2) NOT NULL,
    description TEXT,
    related_type VARCHAR(64),
    related_id BIGINT,
    status VARCHAR(32) NOT NULL DEFAULT 'COMPLETED',
    created_by BIGINT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_transaction_tenant_id ON transaction(tenant_id);
CREATE INDEX IF NOT EXISTS idx_transaction_wallet_id ON transaction(wallet_id);
CREATE INDEX IF NOT EXISTS idx_transaction_type ON transaction(type);
CREATE INDEX IF NOT EXISTS idx_transaction_status ON transaction(status);
CREATE INDEX IF NOT EXISTS idx_transaction_deleted ON transaction(deleted);

-- 创建操作日志表
CREATE TABLE IF NOT EXISTS operation_log (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT,
    user_id BIGINT,
    username VARCHAR(128),
    module VARCHAR(64),
    operation VARCHAR(128),
    description TEXT,
    request_method VARCHAR(16),
    request_url VARCHAR(512),
    request_params TEXT,
    response_status INTEGER,
    ip_address VARCHAR(64),
    user_agent TEXT,
    execution_time BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_operation_log_tenant_id ON operation_log(tenant_id);
CREATE INDEX IF NOT EXISTS idx_operation_log_user_id ON operation_log(user_id);
CREATE INDEX IF NOT EXISTS idx_operation_log_module ON operation_log(module);
CREATE INDEX IF NOT EXISTS idx_operation_log_created_at ON operation_log(created_at);
