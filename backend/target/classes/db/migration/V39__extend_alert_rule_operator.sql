-- 扩展预警规则操作符字段长度，兼容 LESS_THAN / GREATER_THAN 等可读性枚举值
ALTER TABLE alert_rule
    ALTER COLUMN threshold_operator TYPE VARCHAR(16);
