-- 统一钱包模型：扩展 tenant_wallet 并迁移旧 wallet 数据

-- 1. 扩展 tenant_wallet，兼容旧 wallet 的关键统计字段
ALTER TABLE tenant_wallet
    ADD COLUMN IF NOT EXISTS currency VARCHAR(16) NOT NULL DEFAULT 'CNY',
    ADD COLUMN IF NOT EXISTS total_income DECIMAL(12, 2) NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS total_expense DECIMAL(12, 2) NOT NULL DEFAULT 0;

-- 2. 迁移旧 wallet 余额到 tenant_wallet（累加策略，并记录迁移流水）
DO $$
DECLARE
    rec RECORD;
    target_wallet_id BIGINT;
    old_balance DECIMAL(12, 2);
BEGIN
    FOR rec IN
        SELECT w.tenant_id, w.balance, w.currency
        FROM wallet w
        WHERE w.deleted = 0
          AND w.balance > 0
    LOOP
        SELECT id, balance INTO target_wallet_id, old_balance
        FROM tenant_wallet
        WHERE tenant_id = rec.tenant_id
        FOR UPDATE;

        IF target_wallet_id IS NULL THEN
            INSERT INTO tenant_wallet (tenant_id, balance, frozen_balance, currency, total_income, total_expense)
            VALUES (rec.tenant_id, rec.balance, 0, COALESCE(rec.currency, 'CNY'), rec.balance, 0)
            RETURNING id INTO target_wallet_id;

            INSERT INTO transaction_record (tenant_id, type, amount, balance_before, balance_after, related_order_no, description)
            VALUES (rec.tenant_id, 'RECHARGE', rec.balance, 0, rec.balance, 'MIGRATE_' || rec.tenant_id, '旧钱包余额迁移入账');
        ELSE
            UPDATE tenant_wallet
            SET balance = balance + rec.balance,
                total_income = total_income + rec.balance,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = target_wallet_id;

            INSERT INTO transaction_record (tenant_id, type, amount, balance_before, balance_after, related_order_no, description)
            VALUES (rec.tenant_id, 'RECHARGE', rec.balance, old_balance, old_balance + rec.balance, 'MIGRATE_' || rec.tenant_id, '旧钱包余额迁移入账');
        END IF;
    END LOOP;
END $$;

-- 3. 迁移旧交易流水（仅迁移未删除记录，类型保持原样以便审计）
INSERT INTO transaction_record (tenant_id, type, amount, balance_before, balance_after, related_order_no, description, created_at)
SELECT
    t.tenant_id,
    COALESCE(NULLIF(t.type, ''), 'LEGACY') AS type,
    t.amount,
    t.balance_before,
    t.balance_after,
    CASE
        WHEN t.related_type IS NOT NULL AND t.related_id IS NOT NULL
            THEN t.related_type || '_' || t.related_id
        ELSE NULL
    END AS related_order_no,
    COALESCE(t.description, '旧系统交易记录迁移') AS description,
    t.created_at
FROM transaction t
WHERE t.deleted = 0
  AND NOT EXISTS (
      SELECT 1 FROM transaction_record tr
      WHERE tr.tenant_id = t.tenant_id
        AND tr.amount = t.amount
        AND tr.balance_before = t.balance_before
        AND tr.balance_after = t.balance_after
        AND tr.created_at = t.created_at
  );

-- 4. 为 tenant_wallet 增加租户唯一索引（若不存在）
CREATE UNIQUE INDEX IF NOT EXISTS idx_tenant_wallet_tenant_id_unique ON tenant_wallet(tenant_id);
