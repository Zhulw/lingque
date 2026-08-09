ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS smtp_host VARCHAR(255);
ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS smtp_port INTEGER;
ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS smtp_username VARCHAR(255);
ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS smtp_password VARCHAR(255);
