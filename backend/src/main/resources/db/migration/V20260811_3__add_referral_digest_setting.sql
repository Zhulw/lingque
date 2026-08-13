-- AI 流量归因日报/周报订阅设置（复用 notification_setting 的 SMTP 配置与收件邮箱）
ALTER TABLE notification_setting
    ADD COLUMN IF NOT EXISTS referral_digest_enabled   BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS referral_digest_frequency VARCHAR(10) DEFAULT 'WEEKLY',
    ADD COLUMN IF NOT EXISTS last_referral_digest_sent_at TIMESTAMPTZ;
