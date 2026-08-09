ALTER TABLE article_image_task
    ADD COLUMN IF NOT EXISTS used_count BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS last_used_at TIMESTAMPTZ;

ALTER TABLE brand_image_template
    DROP CONSTRAINT IF EXISTS uk_brand_image_template_tenant_name;

CREATE UNIQUE INDEX IF NOT EXISTS uk_brand_image_template_tenant_name_active
    ON brand_image_template(tenant_id, name)
    WHERE deleted = 0;
