-- 多品牌支持：品牌注册表 + 检测按品牌隔离
CREATE TABLE IF NOT EXISTS brand (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(128) NOT NULL,
    aliases_json TEXT,
    domain VARCHAR(255),
    industry VARCHAR(128),
    description TEXT,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    deleted INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_brand_tenant ON brand (tenant_id, deleted);
CREATE UNIQUE INDEX IF NOT EXISTS uk_brand_tenant_name ON brand (tenant_id, name) WHERE deleted = 0;

-- 检测任务关联品牌
ALTER TABLE visibility_run ADD COLUMN IF NOT EXISTS brand_id BIGINT;
CREATE INDEX IF NOT EXISTS idx_visibility_run_brand ON visibility_run (tenant_id, brand_id);

-- 从品牌档案回填默认品牌
INSERT INTO brand (id, tenant_id, name, domain, industry, description, is_default, deleted, created_at, updated_at)
SELECT id, tenant_id, brand_name, website, industry, main_products, FALSE, 0, NOW(), NOW()
FROM brand_profile
WHERE deleted = 0
ON CONFLICT DO NOTHING;

-- 每个租户首个品牌设为默认
UPDATE brand b
SET is_default = TRUE
FROM (
    SELECT tenant_id, MIN(id) AS first_id
    FROM brand
    WHERE deleted = 0
    GROUP BY tenant_id
) first_brand
WHERE b.tenant_id = first_brand.tenant_id AND b.id = first_brand.first_id AND b.is_default = FALSE;

-- 历史检测按品牌名回填 brand_id
UPDATE visibility_run r
SET brand_id = b.id
FROM brand b
WHERE b.tenant_id = r.tenant_id
  AND b.name = r.brand_name
  AND r.brand_id IS NULL;
