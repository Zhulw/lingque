-- 扩展 visibility_provider_config，支持按场景配置与成本核算
ALTER TABLE visibility_provider_config
    ADD COLUMN IF NOT EXISTS scenario VARCHAR(64),
    ADD COLUMN IF NOT EXISTS api_key_encrypted VARCHAR(500),
    ADD COLUMN IF NOT EXISTS cost_per_1k_prompt NUMERIC(12, 6),
    ADD COLUMN IF NOT EXISTS cost_per_1k_completion NUMERIC(12, 6);

-- 支持按租户 + 厂商 + 场景查询覆盖配置
CREATE INDEX IF NOT EXISTS idx_visibility_provider_config_scenario
    ON visibility_provider_config (tenant_id, provider, scenario);
