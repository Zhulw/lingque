-- Composite keys make it impossible to attach a child record to a parent owned by another tenant.
CREATE UNIQUE INDEX IF NOT EXISTS uq_acquisition_campaign_tenant_id_id
    ON acquisition_campaign (tenant_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_acquisition_lead_tenant_id_id
    ON acquisition_lead (tenant_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_private_customer_tenant_id_id
    ON private_customer (tenant_id, id);
CREATE UNIQUE INDEX IF NOT EXISTS uq_private_conversation_tenant_id_id
    ON private_conversation (tenant_id, id);

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_acquisition_lead_tenant_campaign') THEN
        ALTER TABLE acquisition_lead ADD CONSTRAINT fk_acquisition_lead_tenant_campaign
            FOREIGN KEY (tenant_id, campaign_id) REFERENCES acquisition_campaign (tenant_id, id) ON DELETE CASCADE;
    END IF;
END $$;

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_acquisition_touchpoint_tenant_lead') THEN
        ALTER TABLE acquisition_touchpoint ADD CONSTRAINT fk_acquisition_touchpoint_tenant_lead
            FOREIGN KEY (tenant_id, lead_id) REFERENCES acquisition_lead (tenant_id, id) ON DELETE CASCADE;
    END IF;
END $$;

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_private_conversation_tenant_customer') THEN
        ALTER TABLE private_conversation ADD CONSTRAINT fk_private_conversation_tenant_customer
            FOREIGN KEY (tenant_id, customer_id) REFERENCES private_customer (tenant_id, id) ON DELETE CASCADE;
    END IF;
END $$;

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_private_message_tenant_conversation') THEN
        ALTER TABLE private_message ADD CONSTRAINT fk_private_message_tenant_conversation
            FOREIGN KEY (tenant_id, conversation_id) REFERENCES private_conversation (tenant_id, id) ON DELETE CASCADE;
    END IF;
END $$;

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_private_followup_tenant_customer') THEN
        ALTER TABLE private_followup_task ADD CONSTRAINT fk_private_followup_tenant_customer
            FOREIGN KEY (tenant_id, customer_id) REFERENCES private_customer (tenant_id, id) ON DELETE CASCADE;
    END IF;
END $$;

DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_private_followup_tenant_conversation') THEN
        ALTER TABLE private_followup_task ADD CONSTRAINT fk_private_followup_tenant_conversation
            FOREIGN KEY (tenant_id, conversation_id) REFERENCES private_conversation (tenant_id, id) ON DELETE CASCADE;
    END IF;
END $$;
