-- Composite and partial indexes for the highest-frequency tenant dashboards.
CREATE INDEX IF NOT EXISTS idx_article_tenant_active_created
    ON article (tenant_id, created_at DESC)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_article_tenant_active_publish_created
    ON article (tenant_id, publish_status, created_at DESC)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_visibility_run_tenant_active_status_created
    ON visibility_run (tenant_id, status, created_at DESC)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_crawler_task_tenant_active_status_created
    ON crawler_task (tenant_id, status, created_at DESC)
    WHERE deleted = 0;
