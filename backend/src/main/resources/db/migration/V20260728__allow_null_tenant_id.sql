-- 允许 file_record 的 tenant_id 为空（供待实名/未绑定企业的用户上传附件）
ALTER TABLE file_record ALTER COLUMN tenant_id DROP NOT NULL;

-- 允许 enterprise_certification 的 tenant_id 为空（待实名通过后自动创建并绑定企业）
ALTER TABLE enterprise_certification ALTER COLUMN tenant_id DROP NOT NULL;

-- 移除旧版 tenant_id 唯一约束与外键约束
ALTER TABLE enterprise_certification DROP CONSTRAINT IF EXISTS uk_enterprise_certification_tenant;
ALTER TABLE enterprise_certification DROP CONSTRAINT IF EXISTS fk_enterprise_certification_tenant;
