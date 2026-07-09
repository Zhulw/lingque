-- 创建统一的 AI API 调用记录表，替代各业务域分散的用量记录
CREATE TABLE IF NOT EXISTS ai_api_usage
(
    id                  BIGSERIAL PRIMARY KEY,
    tenant_id           BIGINT,
    user_id             BIGINT,
    scenario            VARCHAR(64)  NOT NULL,
    biz_trace_id        VARCHAR(128),
    provider            VARCHAR(64)  NOT NULL,
    model               VARCHAR(128),
    prompt_tokens       INTEGER                   DEFAULT 0,
    completion_tokens   INTEGER                   DEFAULT 0,
    total_tokens        INTEGER                   DEFAULT 0,
    duration_ms         BIGINT,
    status              VARCHAR(32)  NOT NULL,
    error_code          VARCHAR(64),
    error_message       VARCHAR(500),
    estimated_cost      NUMERIC(16, 10),
    created_at          TIMESTAMP WITH TIME ZONE  DEFAULT NOW(),
    deleted             INTEGER                   DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_ai_api_usage_tenant_scenario
    ON ai_api_usage (tenant_id, scenario, created_at);

CREATE INDEX IF NOT EXISTS idx_ai_api_usage_provider_created
    ON ai_api_usage (provider, model, created_at);

CREATE INDEX IF NOT EXISTS idx_ai_api_usage_biz_trace
    ON ai_api_usage (biz_trace_id);
