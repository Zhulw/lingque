-- 修复额度预警唯一索引：排除已软删除记录，避免下个计费周期预警因旧记录占用唯一键而无法触发。
-- 原唯一约束不包含 deleted 列，软删后旧行仍占用 (tenant_id, resource_type, warning_level)，导致新 insert 冲突、预警永久丢失。

ALTER TABLE quota_warning_record DROP CONSTRAINT IF EXISTS uk_quota_warning;

CREATE UNIQUE INDEX IF NOT EXISTS uk_quota_warning_active
    ON quota_warning_record (tenant_id, resource_type, warning_level)
    WHERE deleted = 0;
