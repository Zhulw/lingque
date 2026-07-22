ALTER TABLE file_record
    ADD COLUMN IF NOT EXISTS thumbnail_path TEXT,
    ADD COLUMN IF NOT EXISTS thumbnail_url VARCHAR(512),
    ADD COLUMN IF NOT EXISTS thumbnail_status VARCHAR(32) NOT NULL DEFAULT 'none',
    ADD COLUMN IF NOT EXISTS thumbnail_width INTEGER,
    ADD COLUMN IF NOT EXISTS thumbnail_height INTEGER,
    ADD COLUMN IF NOT EXISTS thumbnail_size BIGINT;

CREATE INDEX IF NOT EXISTS idx_file_record_thumbnail_status
    ON file_record (tenant_id, thumbnail_status, deleted);
