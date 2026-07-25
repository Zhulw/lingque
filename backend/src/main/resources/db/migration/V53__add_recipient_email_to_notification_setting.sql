-- Add recipient_email column to notification_setting table for email alert delivery
ALTER TABLE notification_setting
    ADD COLUMN IF NOT EXISTS recipient_email VARCHAR(500);
