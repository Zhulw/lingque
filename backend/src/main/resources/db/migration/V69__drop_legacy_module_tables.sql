-- ===========================================================================
-- 删除 GEO 工作台精简后已下线模块对应的数据库表
--
-- 这些表对应已被精简的后端模块（详见 CHANGELOG.md「后端模块精简」一节）：
--   acquisition / bottraffic / collaboration / flywheel / schema / site /
--   shopping / brandtruth / geoanalytics / onboarding / privateops /
--   benchmark / customer / dashboard / contenthealth
--
-- 前端 UI 不再引用这些模块，数据库表也保留无用，特此删除以保证数据库
-- 与代码一致。脚本通过 IF EXISTS 保护，避免历史环境差异导致失败。
-- ===========================================================================

-- 团队协作 / 任务模块（collaboration）
DROP TABLE IF EXISTS collaboration_comment CASCADE;
DROP TABLE IF EXISTS collaboration_task CASCADE;

-- 结构化数据模板（schema）
DROP TABLE IF EXISTS schema_template CASCADE;

-- 站点配置（site）
DROP TABLE IF EXISTS site_config CASCADE;
DROP TABLE IF EXISTS site_page CASCADE;

-- 抓取统计（bot traffic）
DROP TABLE IF EXISTS bot_traffic_event CASCADE;

-- AI 购物追踪（shopping）
DROP TABLE IF EXISTS ai_shopping_tracking CASCADE;

-- 品牌真相协议（brandtruth）
DROP TABLE IF EXISTS brand_truth_review_record CASCADE;

-- 客户引导（onboarding）
DROP TABLE IF EXISTS keyword_onboarding_state CASCADE;
DROP TABLE IF EXISTS keyword_question_template CASCADE;
DROP TABLE IF EXISTS keyword_question_item CASCADE;

-- 私域运营（privateops）
DROP TABLE IF EXISTS private_followup_task CASCADE;
DROP TABLE IF EXISTS private_message CASCADE;
DROP TABLE IF EXISTS private_conversation CASCADE;
DROP TABLE IF EXISTS private_customer CASCADE;
DROP TABLE IF EXISTS private_marketing_campaign CASCADE;
DROP TABLE IF EXISTS private_moment_plan CASCADE;
DROP TABLE IF EXISTS ai_employee_profile CASCADE;

-- 内容基准（benchmark）
DROP TABLE IF EXISTS competitor_benchmark CASCADE;
DROP TABLE IF EXISTS content_benchmark CASCADE;

-- 获客中心（acquisition）
DROP TABLE IF EXISTS acquisition_campaign CASCADE;
DROP TABLE IF EXISTS acquisition_lead CASCADE;
DROP TABLE IF EXISTS acquisition_platform_connection CASCADE;
DROP TABLE IF EXISTS acquisition_platform_template CASCADE;
DROP TABLE IF EXISTS acquisition_oauth_state CASCADE;
DROP TABLE IF EXISTS acquisition_touchpoint CASCADE;
DROP TABLE IF EXISTS acquisition_center CASCADE;

-- 客户支持工单（customer）
DROP TABLE IF EXISTS customer_support_ticket CASCADE;

-- 内容健康审计已迁移至 monitoring.contenthealth，原 content_health 表下线
DROP TABLE IF EXISTS content_health_audit CASCADE;

-- 其他被下线模块的残留表
DROP TABLE IF EXISTS enterprise_prospect CASCADE;