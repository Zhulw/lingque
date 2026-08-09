-- Scheduled work must retain the creating user so it can resolve only that
-- user's AI and notification credentials when no HTTP request context exists.
ALTER TABLE automation ADD COLUMN IF NOT EXISTS user_id BIGINT;
UPDATE automation item
SET user_id = (
    SELECT u.id FROM sys_user u
    WHERE u.tenant_id = item.tenant_id AND COALESCE(u.deleted, 0) = 0
    ORDER BY CASE WHEN u.role = 'TENANT_ADMIN' THEN 0 ELSE 1 END, u.id LIMIT 1
)
WHERE item.user_id IS NULL;
CREATE INDEX IF NOT EXISTS idx_automation_owner
    ON automation (tenant_id, user_id) WHERE deleted = 0;

ALTER TABLE competitor_profile ADD COLUMN IF NOT EXISTS user_id BIGINT;
UPDATE competitor_profile item
SET user_id = (
    SELECT u.id FROM sys_user u
    WHERE u.tenant_id = item.tenant_id AND COALESCE(u.deleted, 0) = 0
    ORDER BY CASE WHEN u.role = 'TENANT_ADMIN' THEN 0 ELSE 1 END, u.id LIMIT 1
)
WHERE item.user_id IS NULL;
CREATE INDEX IF NOT EXISTS idx_competitor_profile_owner
    ON competitor_profile (tenant_id, user_id) WHERE deleted = 0;

ALTER TABLE alert_rule ADD COLUMN IF NOT EXISTS user_id BIGINT;
UPDATE alert_rule item
SET user_id = (
    SELECT u.id FROM sys_user u
    WHERE u.tenant_id = item.tenant_id AND COALESCE(u.deleted, 0) = 0
    ORDER BY CASE WHEN u.role = 'TENANT_ADMIN' THEN 0 ELSE 1 END, u.id LIMIT 1
)
WHERE item.user_id IS NULL;
CREATE INDEX IF NOT EXISTS idx_alert_rule_owner
    ON alert_rule (tenant_id, user_id) WHERE deleted = 0;
