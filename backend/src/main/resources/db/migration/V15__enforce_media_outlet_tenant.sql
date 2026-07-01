UPDATE media_outlet
SET tenant_id = 1
WHERE tenant_id IS NULL;

ALTER TABLE media_outlet
ALTER COLUMN tenant_id SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_media_outlet_tenant_available
ON media_outlet (tenant_id, deleted, is_available);
