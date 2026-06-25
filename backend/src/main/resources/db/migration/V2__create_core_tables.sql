CREATE TABLE IF NOT EXISTS tenant (
    id BIGINT PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    short_name VARCHAR(64),
    industry VARCHAR(128),
    contact_name VARCHAR(64),
    contact_phone VARCHAR(32),
    contact_email VARCHAR(128),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    remark TEXT,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_tenant_status ON tenant(status);
CREATE INDEX IF NOT EXISTS idx_tenant_deleted ON tenant(deleted);

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT,
    username VARCHAR(64) NOT NULL,
    email VARCHAR(128),
    phone VARCHAR(32),
    password_hash VARCHAR(255) NOT NULL,
    real_name VARCHAR(64),
    role VARCHAR(32) NOT NULL DEFAULT 'TENANT_ADMIN',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    last_login_at TIMESTAMPTZ,
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_sys_user_username UNIQUE(username)
);

CREATE INDEX IF NOT EXISTS idx_sys_user_tenant_id ON sys_user(tenant_id);
CREATE INDEX IF NOT EXISTS idx_sys_user_status ON sys_user(status);
CREATE INDEX IF NOT EXISTS idx_sys_user_deleted ON sys_user(deleted);

CREATE TABLE IF NOT EXISTS brand_profile (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    brand_name VARCHAR(128) NOT NULL,
    company_name VARCHAR(128),
    website VARCHAR(255),
    industry VARCHAR(128),
    main_products TEXT,
    target_customers TEXT,
    core_advantages TEXT,
    competitors TEXT,
    brand_tone TEXT,
    forbidden_words TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_brand_profile_tenant_id ON brand_profile(tenant_id);
CREATE INDEX IF NOT EXISTS idx_brand_profile_status ON brand_profile(status);
CREATE INDEX IF NOT EXISTS idx_brand_profile_deleted ON brand_profile(deleted);
