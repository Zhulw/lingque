-- AI 流量归因 2.0：UTM 自定义渠道识别
-- 事件与会话均记录 UTM 渠道参数（默认 NULL，无 UTM 时报表按 'direct' 归入直接访问）
ALTER TABLE ai_referral_event
    ADD COLUMN IF NOT EXISTS utm_source   VARCHAR(64),
    ADD COLUMN IF NOT EXISTS utm_medium   VARCHAR(64),
    ADD COLUMN IF NOT EXISTS utm_campaign VARCHAR(64),
    ADD COLUMN IF NOT EXISTS utm_content  VARCHAR(128);

ALTER TABLE ai_referral_session
    ADD COLUMN IF NOT EXISTS utm_source   VARCHAR(64),
    ADD COLUMN IF NOT EXISTS utm_medium   VARCHAR(64),
    ADD COLUMN IF NOT EXISTS utm_campaign VARCHAR(64),
    ADD COLUMN IF NOT EXISTS utm_content  VARCHAR(128);
