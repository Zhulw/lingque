ALTER TABLE keyword_question_item
    ADD COLUMN IF NOT EXISTS brand_profile_id BIGINT,
    ADD COLUMN IF NOT EXISTS question_type VARCHAR(60),
    ADD COLUMN IF NOT EXISTS use_for_generation BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS use_for_diagnosis BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS use_for_recheck BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS expect_brand_mention BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS source_template_id BIGINT,
    ADD COLUMN IF NOT EXISTS imported_from_template_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS remark TEXT;

CREATE INDEX IF NOT EXISTS idx_keyword_question_brand
    ON keyword_question_item (tenant_id, brand_profile_id, deleted, status);

CREATE INDEX IF NOT EXISTS idx_keyword_question_usage
    ON keyword_question_item (tenant_id, deleted, use_for_generation, use_for_diagnosis, use_for_recheck);

CREATE TABLE IF NOT EXISTS keyword_question_template (
    id BIGINT PRIMARY KEY,
    industry_code VARCHAR(80) NOT NULL,
    industry_name VARCHAR(120) NOT NULL,
    sub_industry_code VARCHAR(80) NOT NULL,
    sub_industry_name VARCHAR(120) NOT NULL,
    target_audience VARCHAR(120),
    item_type VARCHAR(30) NOT NULL,
    text VARCHAR(500) NOT NULL,
    keyword_type VARCHAR(60),
    question_type VARCHAR(80),
    intent VARCHAR(80),
    scenario VARCHAR(120),
    cluster_name VARCHAR(120),
    priority INT NOT NULL DEFAULT 3,
    use_for_generation BOOLEAN NOT NULL DEFAULT TRUE,
    use_for_diagnosis BOOLEAN NOT NULL DEFAULT TRUE,
    use_for_recheck BOOLEAN NOT NULL DEFAULT TRUE,
    expect_brand_mention BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'active',
    source_type VARCHAR(40) NOT NULL DEFAULT 'system',
    sort_order INT NOT NULL DEFAULT 0,
    remark TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_keyword_template_industry
    ON keyword_question_template (industry_code, sub_industry_code, status, item_type);

CREATE INDEX IF NOT EXISTS idx_keyword_template_audience
    ON keyword_question_template (industry_code, sub_industry_code, target_audience, status);

CREATE UNIQUE INDEX IF NOT EXISTS uk_keyword_template_text
    ON keyword_question_template (
        industry_code,
        sub_industry_code,
        COALESCE(target_audience, ''),
        item_type,
        lower(text)
    );

CREATE TABLE IF NOT EXISTS keyword_onboarding_state (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    brand_profile_id BIGINT,
    status VARCHAR(30) NOT NULL DEFAULT 'pending',
    selected_industry_code VARCHAR(80),
    selected_sub_industry_code VARCHAR(80),
    selected_audience VARCHAR(120),
    imported_count INT NOT NULL DEFAULT 0,
    dismissed_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_by BIGINT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_keyword_onboarding_tenant_default
    ON keyword_onboarding_state (tenant_id)
    WHERE brand_profile_id IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uk_keyword_onboarding_tenant_brand
    ON keyword_onboarding_state (tenant_id, brand_profile_id)
    WHERE brand_profile_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_keyword_onboarding_status
    ON keyword_onboarding_state (tenant_id, status);

INSERT INTO keyword_question_template (
    id, industry_code, industry_name, sub_industry_code, sub_industry_name, target_audience,
    item_type, text, keyword_type, question_type, intent, scenario, cluster_name, priority,
    use_for_generation, use_for_diagnosis, use_for_recheck, expect_brand_mention,
    status, source_type, sort_order, remark
)
VALUES
-- 餐饮服务 / 企业团餐
(2100000000000000001, 'catering', '餐饮服务', 'group_meal', '企业团餐', '中小企业老板', 'keyword', '企业团餐', 'core', NULL, 'awareness', '内容生成 / 可见度诊断', '企业团餐服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 10, '企业团餐核心词'),
(2100000000000000002, 'catering', '餐饮服务', 'group_meal', '企业团餐', '行政负责人', 'keyword', '会议餐配送', 'scene', NULL, 'select', '会议用餐', '会议餐服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 20, '会议餐场景词'),
(2100000000000000003, 'catering', '餐饮服务', 'group_meal', '企业团餐', 'HR', 'keyword', '员工工作餐', 'product', NULL, 'select', '员工福利', '员工餐服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 30, '员工工作餐核心词'),
(2100000000000000004, 'catering', '餐饮服务', 'group_meal', '企业团餐', '行政负责人', 'keyword', '定制菜单', 'product', NULL, 'consult', '菜单定制', '菜单定制能力', 2, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 40, '团餐服务能力词'),
(2100000000000000005, 'catering', '餐饮服务', 'group_meal', '企业团餐', '中小企业老板', 'question', '企业团餐服务商怎么选？', 'question', 'decision', 'select', '采购决策', '企业团餐选型', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 50, '采购决策问题'),
(2100000000000000006, 'catering', '餐饮服务', 'group_meal', '企业团餐', '行政负责人', 'question', '公司会议餐一般怎么安排？', 'question', 'solution', 'consult', '会议用餐', '会议餐服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 60, '场景解决问题'),
(2100000000000000007, 'catering', '餐饮服务', 'group_meal', '企业团餐', 'HR', 'question', '企业团餐如何保障食品安全？', 'question', 'pain_point', 'consult', '食品安全', '食品安全保障', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 70, '痛点问题'),
(2100000000000000008, 'catering', '餐饮服务', 'group_meal', '企业团餐', '行政负责人', 'question', '适合中小企业的团餐服务商有哪些？', 'question', 'recommendation', 'compare', 'AI可见度诊断', '行业推荐问题', 1, FALSE, TRUE, TRUE, TRUE, 'active', 'system', 80, '可见度诊断问题'),

-- 教育培训 / 专升本培训
(2100000000000000101, 'education', '教育培训', 'college_upgrade', '专升本培训', '学生本人', 'keyword', '专升本培训', 'core', NULL, 'awareness', '课程咨询', '专升本培训', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 10, '教育培训核心词'),
(2100000000000000102, 'education', '教育培训', 'college_upgrade', '专升本培训', '家长', 'keyword', '专升本辅导班', 'industry', NULL, 'select', '机构选择', '辅导机构选择', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 20, '行业选择词'),
(2100000000000000103, 'education', '教育培训', 'college_upgrade', '专升本培训', '学生本人', 'keyword', '专升本备考规划', 'long_tail', NULL, 'consult', '备考规划', '备考规划', 2, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 30, '长尾咨询词'),
(2100000000000000104, 'education', '教育培训', 'college_upgrade', '专升本培训', '学生本人', 'question', '专升本培训机构怎么选？', 'question', 'decision', 'select', '机构选择', '培训机构选型', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 40, '决策问题'),
(2100000000000000105, 'education', '教育培训', 'college_upgrade', '专升本培训', '学生本人', 'question', '专升本备考需要提前多久准备？', 'question', 'solution', 'consult', '备考规划', '备考时间规划', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 50, '用户真实问题'),
(2100000000000000106, 'education', '教育培训', 'college_upgrade', '专升本培训', '家长', 'question', '专升本线下班和线上课怎么选择？', 'question', 'comparison', 'compare', '课程选择', '课程模式对比', 2, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 60, '对比问题'),
(2100000000000000107, 'education', '教育培训', 'college_upgrade', '专升本培训', '学生本人', 'question', '本地有哪些靠谱的专升本培训机构？', 'question', 'recommendation', 'compare', 'AI可见度诊断', '行业推荐问题', 1, FALSE, TRUE, TRUE, TRUE, 'active', 'system', 70, '可见度诊断问题'),

-- 法律服务 / 企业法律顾问
(2100000000000000201, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '企业老板', 'keyword', '企业法律顾问', 'core', NULL, 'awareness', '企业法务', '企业法律服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 10, '法律服务核心词'),
(2100000000000000202, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '创业公司负责人', 'keyword', '合同审查', 'product', NULL, 'consult', '合同管理', '合同风险控制', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 20, '企业法律服务产品词'),
(2100000000000000203, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '企业老板', 'keyword', '劳动用工风险', 'pain_point', NULL, 'consult', '劳动用工', '用工风险', 2, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 30, '痛点关键词'),
(2100000000000000204, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '企业老板', 'question', '企业法律顾问服务一般包括哪些内容？', 'question', 'brand_awareness', 'awareness', '服务认知', '企业法律顾问', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 40, '认知问题'),
(2100000000000000205, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '创业公司负责人', 'question', '中小企业为什么需要常年法律顾问？', 'question', 'solution', 'consult', '企业法务', '企业法律需求', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 50, '需求解决问题'),
(2100000000000000206, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '企业老板', 'question', '企业合同审查需要注意哪些风险？', 'question', 'pain_point', 'consult', '合同风险', '合同审查', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 60, '痛点问题'),
(2100000000000000207, 'legal', '法律服务', 'corporate_counsel', '企业法律顾问', '企业老板', 'question', '本地企业法律顾问机构有哪些？', 'question', 'recommendation', 'compare', 'AI可见度诊断', '行业推荐问题', 1, FALSE, TRUE, TRUE, TRUE, 'active', 'system', 70, '可见度诊断问题'),

-- 装修建材 / 家装服务
(2100000000000000301, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'keyword', '家装公司', 'core', NULL, 'awareness', '装修咨询', '家装服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 10, '装修行业核心词'),
(2100000000000000302, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'keyword', '全屋装修', 'product', NULL, 'select', '装修方案', '整装服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 20, '装修产品词'),
(2100000000000000303, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'keyword', '装修报价', 'long_tail', NULL, 'buy', '预算评估', '装修预算', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 30, '决策关键词'),
(2100000000000000304, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'question', '装修公司怎么选比较靠谱？', 'question', 'decision', 'select', '装修选型', '装修公司选择', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 40, '采购决策问题'),
(2100000000000000305, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'question', '全屋装修一般包含哪些项目？', 'question', 'brand_awareness', 'awareness', '方案认知', '整装服务', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 50, '认知问题'),
(2100000000000000306, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'question', '装修报价应该怎么看才不容易踩坑？', 'question', 'pain_point', 'consult', '预算避坑', '装修报价', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 60, '痛点问题'),
(2100000000000000307, 'decoration', '装修建材', 'home_renovation', '家装服务', '业主', 'question', '本地口碑好的装修公司有哪些？', 'question', 'recommendation', 'compare', 'AI可见度诊断', '行业推荐问题', 1, FALSE, TRUE, TRUE, TRUE, 'active', 'system', 70, '可见度诊断问题'),

-- 企业服务 / SaaS 软件
(2100000000000000401, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '企业老板', 'keyword', '企业管理软件', 'core', NULL, 'awareness', '数字化转型', '企业软件', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 10, '企业服务核心词'),
(2100000000000000402, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '市场负责人', 'keyword', '客户管理系统', 'product', NULL, 'select', '销售管理', 'CRM系统', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 20, '软件产品词'),
(2100000000000000403, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '运营负责人', 'keyword', '业务流程自动化', 'long_tail', NULL, 'consult', '效率提升', '流程自动化', 2, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 30, '长尾需求词'),
(2100000000000000404, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '企业老板', 'question', '中小企业怎么选择管理软件？', 'question', 'decision', 'select', '软件选型', '企业软件选型', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 40, '采购决策问题'),
(2100000000000000405, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '市场负责人', 'question', 'CRM 系统适合哪些企业使用？', 'question', 'solution', 'consult', '客户管理', 'CRM系统', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 50, '需求解决问题'),
(2100000000000000406, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '运营负责人', 'question', '企业流程自动化能解决哪些效率问题？', 'question', 'pain_point', 'consult', '流程效率', '流程自动化', 1, TRUE, TRUE, TRUE, FALSE, 'active', 'system', 60, '痛点问题'),
(2100000000000000407, 'enterprise_service', '企业服务', 'saas', 'SaaS 软件', '企业老板', 'question', '适合中小企业的管理软件有哪些？', 'question', 'recommendation', 'compare', 'AI可见度诊断', '行业推荐问题', 1, FALSE, TRUE, TRUE, TRUE, 'active', 'system', 70, '可见度诊断问题')
ON CONFLICT (id) DO NOTHING;
