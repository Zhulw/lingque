CREATE TABLE IF NOT EXISTS brand_knowledge_item (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    brand_profile_id BIGINT,
    category VARCHAR(40) NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    source_type VARCHAR(40) NOT NULL DEFAULT 'manual',
    source_name VARCHAR(255),
    confidence_score NUMERIC(5,2) DEFAULT 80,
    status VARCHAR(30) NOT NULL DEFAULT 'active',
    sort_order INT NOT NULL DEFAULT 0,
    deleted INT NOT NULL DEFAULT 0,
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_brand_knowledge_tenant
    ON brand_knowledge_item (tenant_id, deleted, category, status);

CREATE INDEX IF NOT EXISTS idx_brand_knowledge_brand
    ON brand_knowledge_item (brand_profile_id, deleted);


CREATE TABLE IF NOT EXISTS keyword_question_item (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    item_type VARCHAR(30) NOT NULL,
    keyword_type VARCHAR(40),
    text VARCHAR(500) NOT NULL,
    normalized_text VARCHAR(500),
    intent VARCHAR(80),
    cluster_name VARCHAR(120),
    scenario VARCHAR(120),
    priority INT NOT NULL DEFAULT 3,
    search_volume BIGINT DEFAULT 0,
    competition NUMERIC(6,4),
    trend NUMERIC(8,2),
    status VARCHAR(30) NOT NULL DEFAULT 'active',
    source_type VARCHAR(40) NOT NULL DEFAULT 'manual',
    deleted INT NOT NULL DEFAULT 0,
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_keyword_question_tenant
    ON keyword_question_item (tenant_id, deleted, item_type, keyword_type, status);

CREATE INDEX IF NOT EXISTS idx_keyword_question_cluster
    ON keyword_question_item (tenant_id, deleted, cluster_name);

CREATE UNIQUE INDEX IF NOT EXISTS uk_keyword_question_text
    ON keyword_question_item (tenant_id, lower(text))
    WHERE deleted = 0;


-- 从已有 brand_profile 自动初始化一批品牌知识项，避免页面上线后是空的。
INSERT INTO brand_knowledge_item (
    id, tenant_id, brand_profile_id, category, title, content,
    source_type, source_name, confidence_score, status, sort_order, deleted, created_at, updated_at
)
SELECT
    (EXTRACT(EPOCH FROM NOW())::BIGINT * 1000000 + row_number() over ())::BIGINT,
    tenant_id,
    id,
    'company',
    COALESCE(brand_name, company_name, '品牌基础信息'),
    CONCAT_WS(E'\n',
        NULLIF(company_name, ''),
        NULLIF(website, ''),
        NULLIF(industry, ''),
        NULLIF(target_customers, '')
    ),
    'brand_profile',
    '品牌画像',
    85,
    'active',
    10,
    0,
    NOW(),
    NOW()
FROM brand_profile
WHERE deleted = 0
  AND (
      COALESCE(company_name, '') <> ''
      OR COALESCE(website, '') <> ''
      OR COALESCE(industry, '') <> ''
      OR COALESCE(target_customers, '') <> ''
  )
  AND NOT EXISTS (
      SELECT 1 FROM brand_knowledge_item bki
      WHERE bki.brand_profile_id = brand_profile.id
        AND bki.category = 'company'
        AND bki.deleted = 0
  );

INSERT INTO brand_knowledge_item (
    id, tenant_id, brand_profile_id, category, title, content,
    source_type, source_name, confidence_score, status, sort_order, deleted, created_at, updated_at
)
SELECT
    (EXTRACT(EPOCH FROM NOW())::BIGINT * 1000000 + 10000 + row_number() over ())::BIGINT,
    tenant_id,
    id,
    'product',
    '产品与服务',
    main_products,
    'brand_profile',
    '品牌画像',
    85,
    'active',
    20,
    0,
    NOW(),
    NOW()
FROM brand_profile
WHERE deleted = 0
  AND COALESCE(main_products, '') <> ''
  AND NOT EXISTS (
      SELECT 1 FROM brand_knowledge_item bki
      WHERE bki.brand_profile_id = brand_profile.id
        AND bki.category = 'product'
        AND bki.deleted = 0
  );

INSERT INTO brand_knowledge_item (
    id, tenant_id, brand_profile_id, category, title, content,
    source_type, source_name, confidence_score, status, sort_order, deleted, created_at, updated_at
)
SELECT
    (EXTRACT(EPOCH FROM NOW())::BIGINT * 1000000 + 20000 + row_number() over ())::BIGINT,
    tenant_id,
    id,
    'proof',
    '核心优势与背书',
    core_advantages,
    'brand_profile',
    '品牌画像',
    80,
    'active',
    30,
    0,
    NOW(),
    NOW()
FROM brand_profile
WHERE deleted = 0
  AND COALESCE(core_advantages, '') <> ''
  AND NOT EXISTS (
      SELECT 1 FROM brand_knowledge_item bki
      WHERE bki.brand_profile_id = brand_profile.id
        AND bki.category = 'proof'
        AND bki.deleted = 0
  );


-- 从旧 keyword 表同步到新问题库，保留旧模块兼容。
INSERT INTO keyword_question_item (
    id, tenant_id, item_type, keyword_type, text, normalized_text,
    priority, search_volume, competition, trend, status, source_type, deleted, created_at, updated_at
)
SELECT
    id,
    tenant_id,
    CASE WHEN category = 'question' THEN 'question' ELSE 'keyword' END,
    category,
    word,
    lower(word),
    3,
    COALESCE(search_volume, 0),
    competition,
    trend,
    lower(COALESCE(status, 'active')),
    'legacy_keyword',
    deleted,
    created_at,
    updated_at
FROM keyword
WHERE deleted = 0
ON CONFLICT DO NOTHING;
