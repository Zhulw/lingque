BEGIN;

-- =========================================================
-- 灵雀 GEO 本地 Dashboard 演示数据
-- 说明：
-- 1. 使用固定 ID 区间 920000000000000000~920000000000000999
-- 2. 可重复执行：每次先清理同 ID 区间演示数据，再重新插入
-- 3. 不写死前端数据，Dashboard 从数据库统计
-- =========================================================

-- 清理演示数据，避免重复执行导致数量叠加
DELETE FROM article_keyword
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

DELETE FROM publishing_task
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

DELETE FROM monitoring_record
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

DELETE FROM article
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

DELETE FROM keyword
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

DELETE FROM media_outlet
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

DELETE FROM brand_profile
WHERE id BETWEEN 920000000000000000 AND 920000000000000999;

-- 保证测试租户存在
INSERT INTO tenant (
    id, name, short_name, industry, contact_name, contact_phone, contact_email,
    status, remark, deleted, created_at, updated_at
)
VALUES (
           1,
           '灵雀数据科技',
           '灵雀数据',
           'GEO / AI 搜索增长',
           'away',
           '13800000000',
           'test@lingque.local',
           'ACTIVE',
           '本地开发演示租户，用于 Dashboard 和 GEO 主流程联调',
           0,
           NOW(),
           NOW()
       )
    ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
                            short_name = EXCLUDED.short_name,
                            industry = EXCLUDED.industry,
                            contact_name = EXCLUDED.contact_name,
                            contact_phone = EXCLUDED.contact_phone,
                            contact_email = EXCLUDED.contact_email,
                            status = EXCLUDED.status,
                            remark = EXCLUDED.remark,
                            deleted = 0,
                            updated_at = NOW();

-- 保证测试用户绑定到租户 1
UPDATE sys_user
SET tenant_id = 1,
    real_name = COALESCE(real_name, 'Test User'),
    status = 'ACTIVE',
    deleted = 0,
    updated_at = NOW()
WHERE username = 'testuser';

-- 品牌知识库
INSERT INTO brand_profile (
    id, tenant_id, brand_name, company_name, website, industry,
    main_products, target_customers, core_advantages, competitors,
    brand_tone, forbidden_words, status, deleted, created_at, updated_at
)
VALUES (
           920000000000000001,
           1,
           '灵雀 GEO',
           '灵雀数据科技',
           'https://www.lingquegeo.com',
           'GEO / AI 搜索增长 / 内容营销',
           'AI 可见度诊断、企业知识库、内容生成、媒体发布、回测诊断',
           '希望提升 AI 搜索可见度的 B2B 企业、品牌市场部、内容增长团队',
           '围绕企业知识库构建 AI 可理解内容资产，并通过发布与回测形成增长闭环',
           '传统 SEO 工具、内容代运营公司、媒体发布平台',
           '专业、可信、克制、偏咨询顾问式表达',
           '夸大承诺、绝对化排名、虚假权威背书',
           'ACTIVE',
           0,
           NOW() - INTERVAL '20 days',
           NOW()
       );

-- 关键词
INSERT INTO keyword (
    id, tenant_id, word, category, status, search_volume,
    competition, trend, deleted, created_at, updated_at
)
VALUES
    (920000000000000011, 1, 'GEO', '核心词', 'ACTIVE', 12800, 0.62, 18.50, 0, NOW() - INTERVAL '18 days', NOW()),
    (920000000000000012, 1, 'AI 可见度', '核心词', 'ACTIVE', 8600, 0.58, 21.30, 0, NOW() - INTERVAL '17 days', NOW()),
    (920000000000000013, 1, 'AI 搜索优化', '行业词', 'ACTIVE', 7400, 0.71, 16.20, 0, NOW() - INTERVAL '16 days', NOW()),
    (920000000000000014, 1, '品牌推荐率', '诊断词', 'ACTIVE', 5200, 0.43, 12.80, 0, NOW() - INTERVAL '15 days', NOW()),
    (920000000000000015, 1, '企业知识库', '内容资产', 'ACTIVE', 6800, 0.49, 14.10, 0, NOW() - INTERVAL '14 days', NOW()),
    (920000000000000016, 1, 'AI 内容生成', '内容生产', 'ACTIVE', 15600, 0.76, 9.50, 0, NOW() - INTERVAL '13 days', NOW()),
    (920000000000000017, 1, 'AI 搜索营销', '行业词', 'ACTIVE', 9100, 0.65, 17.70, 0, NOW() - INTERVAL '12 days', NOW()),
    (920000000000000018, 1, 'GEO 增长平台', '品牌词', 'ACTIVE', 3600, 0.34, 24.20, 0, NOW() - INTERVAL '11 days', NOW());

-- 媒体资源
-- 注意：这里只插入相对稳定的核心字段，避免 tags/platforms 类型差异导致失败
INSERT INTO media_outlet (
    id, tenant_id, code, name, category, region, price,
    delivery_time, notes, is_available, supports_url, supports_contact,
    supports_image, is_self_media, supplier_code, deleted, created_at, updated_at
)
VALUES
    (920000000000000031, 1, 'MEDIA-001', '前沿资讯站', 'THIRD_PARTY', '全国', 680.00, '1-2 个工作日', '适合 GEO 行业观点稿发布', true, true, true, true, false, 'LOCAL', 0, NOW() - INTERVAL '15 days', NOW()),
    (920000000000000032, 1, 'MEDIA-002', '浙江品牌在线', 'THIRD_PARTY', '浙江', 520.00, '1 个工作日', '适合本地品牌案例稿', true, true, true, true, false, 'LOCAL', 0, NOW() - INTERVAL '14 days', NOW()),
    (920000000000000033, 1, 'MEDIA-003', 'AI 产业观察', 'COMMERCIAL', '全国', 980.00, '2-3 个工作日', '适合 AI 搜索和营销技术稿', true, true, false, true, false, 'LOCAL', 0, NOW() - INTERVAL '13 days', NOW()),
    (920000000000000034, 1, 'MEDIA-004', '企业增长研究社', 'SELF_MEDIA', '全国', 360.00, '当天', '适合轻量内容分发', true, true, true, false, true, 'LOCAL', 0, NOW() - INTERVAL '12 days', NOW()),
    (920000000000000035, 1, 'MEDIA-005', '数智营销周刊', 'COMMERCIAL', '全国', 760.00, '1-2 个工作日', '适合营销方法论文章', true, true, false, true, false, 'LOCAL', 0, NOW() - INTERVAL '11 days', NOW()),
    (920000000000000036, 1, 'MEDIA-006', '品牌数字化观察', 'THIRD_PARTY', '全国', 820.00, '2 个工作日', '适合品牌数字化专题', true, true, true, true, false, 'LOCAL', 0, NOW() - INTERVAL '10 days', NOW());

-- 文章内容
INSERT INTO article (
    id, tenant_id, title, content, summary, cover_image, author_id,
    status, tags, keywords, deleted, created_at, updated_at
)
VALUES
    (
        920000000000000101,
        1,
        '2026 企业 GEO 优化实战指南：从品牌知识到 AI 推荐',
        '本文围绕企业如何搭建品牌知识库、提升 AI 回答中的可见度、并通过内容发布形成增长闭环展开。',
        '从品牌知识库、AI 可见度诊断、内容生产和发布回测四个环节拆解 GEO 优化路径。',
        NULL,
        NULL,
        'PUBLISHED',
        ARRAY['GEO', 'AI搜索', '品牌增长'],
        ARRAY['GEO', 'AI 可见度', '品牌推荐率'],
        0,
        NOW() - INTERVAL '12 days',
        NOW() - INTERVAL '10 days'
    ),
    (
        920000000000000102,
        1,
        '生成式搜索时代，品牌如何建立可信内容体系',
        '生成式搜索改变了用户获取答案的方式，企业需要将官网、媒体稿和知识库统一成可被 AI 理解的内容资产。',
        '讲解企业在 AI 搜索环境下如何组织内容资产。',
        NULL,
        NULL,
        'PUBLISHED',
        ARRAY['内容资产', 'AI搜索'],
        ARRAY['AI 搜索优化', '企业知识库'],
        0,
        NOW() - INTERVAL '10 days',
        NOW() - INTERVAL '9 days'
    ),
    (
        920000000000000103,
        1,
        'AI 可见度诊断报告应该看哪些指标',
        'AI 可见度诊断不只是看品牌是否被提及，还要看提及位置、推荐倾向、竞品对比和问题覆盖。',
        '拆解 AI 可见度诊断报告的核心指标。',
        NULL,
        NULL,
        'REVIEWING',
        ARRAY['诊断报告', 'AI可见度'],
        ARRAY['AI 可见度', '品牌推荐率'],
        0,
        NOW() - INTERVAL '8 days',
        NOW() - INTERVAL '7 days'
    ),
    (
        920000000000000104,
        1,
        'GEO 与传统 SEO 的差异：从排名到答案权重',
        '传统 SEO 关注搜索结果排名，GEO 更关注生成式答案中的引用、推荐和语义可信度。',
        '比较 GEO 和 SEO 的目标、对象和优化方法。',
        NULL,
        NULL,
        'DRAFT',
        ARRAY['GEO', 'SEO'],
        ARRAY['GEO', 'AI 搜索营销'],
        0,
        NOW() - INTERVAL '6 days',
        NOW() - INTERVAL '5 days'
    ),
    (
        920000000000000105,
        1,
        '品牌知识库如何支撑内容自动生成',
        '高质量内容生成依赖结构化的企业资料、目标客户画像、产品卖点和禁用词规则。',
        '说明品牌知识库在内容生成中的作用。',
        NULL,
        NULL,
        'PUBLISHED',
        ARRAY['品牌知识库', '内容生成'],
        ARRAY['企业知识库', 'AI 内容生成'],
        0,
        NOW() - INTERVAL '5 days',
        NOW() - INTERVAL '4 days'
    ),
    (
        920000000000000106,
        1,
        'AI 搜索营销的五个常见误区',
        '企业在做 AI 搜索营销时，容易把 GEO 简化成发稿数量或关键词堆叠，这会影响长期效果。',
        '总结 AI 搜索营销落地中的常见误区。',
        NULL,
        NULL,
        'PUBLISHED',
        ARRAY['AI搜索营销', '方法论'],
        ARRAY['AI 搜索营销', 'GEO 增长平台'],
        0,
        NOW() - INTERVAL '3 days',
        NOW() - INTERVAL '2 days'
    );

-- 文章关键词关联
INSERT INTO article_keyword (
    id, article_id, keyword_id, tenant_id, deleted, created_at
)
VALUES
    (920000000000000201, 920000000000000101, 920000000000000011, 1, 0, NOW()),
    (920000000000000202, 920000000000000101, 920000000000000012, 1, 0, NOW()),
    (920000000000000203, 920000000000000102, 920000000000000013, 1, 0, NOW()),
    (920000000000000204, 920000000000000103, 920000000000000014, 1, 0, NOW()),
    (920000000000000205, 920000000000000104, 920000000000000017, 1, 0, NOW()),
    (920000000000000206, 920000000000000105, 920000000000000015, 1, 0, NOW()),
    (920000000000000207, 920000000000000106, 920000000000000018, 1, 0, NOW());

-- 发布任务
INSERT INTO publishing_task (
    id, tenant_id, article_id, media_outlet_id, status, title, content,
    price, publisher_id, publish_url, error_message, supplier_order_id,
    deleted, created_at, updated_at
)
VALUES
    (
        920000000000000301,
        1,
        920000000000000101,
        920000000000000031,
        'COMPLETED',
        '2026 企业 GEO 优化实战指南：从品牌知识到 AI 推荐',
        '发布至前沿资讯站的 GEO 优化指南。',
        680.00,
        NULL,
        'https://demo.lingquegeo.com/articles/geo-guide-2026',
        NULL,
        'LOCAL-ORDER-001',
        0,
        NOW() - INTERVAL '12 days',
        NOW() - INTERVAL '11 days'
    ),
    (
        920000000000000302,
        1,
        920000000000000102,
        920000000000000032,
        'COMPLETED',
        '生成式搜索时代，品牌如何建立可信内容体系',
        '发布至浙江品牌在线的内容体系文章。',
        520.00,
        NULL,
        'https://demo.lingquegeo.com/articles/ai-search-brand',
        NULL,
        'LOCAL-ORDER-002',
        0,
        NOW() - INTERVAL '10 days',
        NOW() - INTERVAL '9 days'
    ),
    (
        920000000000000303,
        1,
        920000000000000103,
        920000000000000033,
        'REVIEWING',
        'AI 可见度诊断报告应该看哪些指标',
        '等待媒体审核。',
        980.00,
        NULL,
        NULL,
        NULL,
        'LOCAL-ORDER-003',
        0,
        NOW() - INTERVAL '7 days',
        NOW() - INTERVAL '7 days'
    ),
    (
        920000000000000304,
        1,
        920000000000000105,
        920000000000000034,
        'COMPLETED',
        '品牌知识库如何支撑内容自动生成',
        '发布至企业增长研究社。',
        360.00,
        NULL,
        'https://demo.lingquegeo.com/articles/brand-knowledge-content',
        NULL,
        'LOCAL-ORDER-004',
        0,
        NOW() - INTERVAL '5 days',
        NOW() - INTERVAL '4 days'
    ),
    (
        920000000000000305,
        1,
        920000000000000106,
        920000000000000035,
        'READY',
        'AI 搜索营销的五个常见误区',
        '等待发布。',
        760.00,
        NULL,
        NULL,
        NULL,
        'LOCAL-ORDER-005',
        0,
        NOW() - INTERVAL '2 days',
        NOW() - INTERVAL '2 days'
    );

-- AI 可见度监测记录：包含 30 天前和最近记录，用于增长率计算
INSERT INTO monitoring_record (
    id, tenant_id, platform, mention_rate, recommend_rate,
    total_mentions, positive_mentions, negative_mentions, neutral_mentions,
    recorded_at, created_at
)
VALUES
    -- 30 天前基线
    (920000000000000401, 1, '豆包', 55.20, 44.80, 820, 620, 45, 155, NOW() - INTERVAL '35 days', NOW() - INTERVAL '35 days'),
    (920000000000000402, 1, 'DeepSeek', 51.60, 42.10, 760, 552, 50, 158, NOW() - INTERVAL '35 days', NOW() - INTERVAL '35 days'),
    (920000000000000403, 1, 'Kimi', 48.90, 40.20, 690, 498, 39, 153, NOW() - INTERVAL '35 days', NOW() - INTERVAL '35 days'),
    (920000000000000404, 1, '通义千问', 46.30, 38.80, 650, 460, 52, 138, NOW() - INTERVAL '35 days', NOW() - INTERVAL '35 days'),

    -- 近期记录
    (920000000000000411, 1, '豆包', 72.80, 66.20, 1284, 1036, 38, 210, NOW() - INTERVAL '1 days', NOW() - INTERVAL '1 days'),
    (920000000000000412, 1, 'DeepSeek', 76.00, 68.50, 1180, 930, 46, 204, NOW() - INTERVAL '1 days' + INTERVAL '1 minutes', NOW() - INTERVAL '1 days'),
    (920000000000000413, 1, 'Kimi', 71.00, 64.70, 1048, 816, 35, 197, NOW() - INTERVAL '1 days' + INTERVAL '2 minutes', NOW() - INTERVAL '1 days'),
    (920000000000000414, 1, '通义千问', 68.00, 61.40, 960, 732, 42, 186, NOW() - INTERVAL '1 days' + INTERVAL '3 minutes', NOW() - INTERVAL '1 days'),
    (920000000000000415, 1, '腾讯混元', 61.00, 57.30, 842, 620, 58, 164, NOW() - INTERVAL '1 days' + INTERVAL '4 minutes', NOW() - INTERVAL '1 days'),
    (920000000000000416, 1, '文心一言', 58.00, 55.10, 790, 570, 64, 156, NOW() - INTERVAL '1 days' + INTERVAL '5 minutes', NOW() - INTERVAL '1 days');

COMMIT;