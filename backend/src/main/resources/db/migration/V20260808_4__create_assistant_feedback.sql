CREATE TABLE IF NOT EXISTS assistant_feedback (
    id BIGSERIAL PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(120),
    rating VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    question TEXT,
    page_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_assistant_feedback_tenant_time
    ON assistant_feedback (tenant_id, created_at DESC);
