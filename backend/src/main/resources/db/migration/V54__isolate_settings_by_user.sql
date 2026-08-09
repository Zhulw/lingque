-- User-owned settings. Existing tenant settings are assigned to the first active
-- user of that tenant so they are not exposed to every member after the upgrade.
ALTER TABLE visibility_provider_config ADD COLUMN IF NOT EXISTS user_id BIGINT;
UPDATE visibility_provider_config config
SET user_id = (
    SELECT u.id FROM sys_user u
    WHERE u.tenant_id = config.tenant_id AND COALESCE(u.deleted, 0) = 0
    ORDER BY CASE WHEN u.role = 'TENANT_ADMIN' THEN 0 ELSE 1 END, u.id LIMIT 1
)
WHERE config.user_id IS NULL;
CREATE INDEX IF NOT EXISTS idx_visibility_provider_config_user
    ON visibility_provider_config (tenant_id, user_id, provider) WHERE deleted = 0;

ALTER TABLE visibility_run ADD COLUMN IF NOT EXISTS user_id BIGINT;
UPDATE visibility_run run
SET user_id = (
    SELECT u.id FROM sys_user u
    WHERE u.tenant_id = run.tenant_id AND COALESCE(u.deleted, 0) = 0
    ORDER BY CASE WHEN u.role = 'TENANT_ADMIN' THEN 0 ELSE 1 END, u.id LIMIT 1
)
WHERE run.user_id IS NULL;

ALTER TABLE notification_setting ADD COLUMN IF NOT EXISTS user_id BIGINT;
UPDATE notification_setting setting
SET user_id = (
    SELECT u.id FROM sys_user u
    WHERE u.tenant_id = setting.tenant_id AND COALESCE(u.deleted, 0) = 0
    ORDER BY CASE WHEN u.role = 'TENANT_ADMIN' THEN 0 ELSE 1 END, u.id LIMIT 1
)
WHERE setting.user_id IS NULL;
CREATE INDEX IF NOT EXISTS idx_notification_setting_user
    ON notification_setting (tenant_id, user_id) WHERE deleted = 0;

CREATE TABLE IF NOT EXISTS user_system_setting (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    concurrency_limit INT NOT NULL DEFAULT 5,
    visibility_threshold INT NOT NULL DEFAULT 30,
    competitor_sensitivity VARCHAR(16) NOT NULL DEFAULT 'medium',
    data_retention_days INT NOT NULL DEFAULT 90,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted INT NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_user_system_setting_owner
    ON user_system_setting (tenant_id, user_id) WHERE deleted = 0;
