-- 修复租户订阅唯一约束：排除已软删除记录。
-- 原 UNIQUE(tenant_id) 不含 deleted 列，软删旧行仍占用唯一键，导致套餐指派/开通时插入新订阅行必然冲突报 500。

ALTER TABLE tenant_subscription DROP CONSTRAINT IF EXISTS uk_tenant_subscription_tenant;

CREATE UNIQUE INDEX IF NOT EXISTS uk_tenant_subscription_active
    ON tenant_subscription (tenant_id)
    WHERE deleted = 0;
