ALTER TABLE ai_referral_event
    ADD COLUMN IF NOT EXISTS event_id VARCHAR(96),
    ADD COLUMN IF NOT EXISTS currency VARCHAR(3) NOT NULL DEFAULT 'CNY',
    ADD COLUMN IF NOT EXISTS order_id VARCHAR(96);

CREATE UNIQUE INDEX IF NOT EXISTS uq_ai_referral_event_tenant_event
    ON ai_referral_event (tenant_id, event_id)
    WHERE event_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_ai_referral_event_tenant_order
    ON ai_referral_event (tenant_id, order_id)
    WHERE order_id IS NOT NULL;
