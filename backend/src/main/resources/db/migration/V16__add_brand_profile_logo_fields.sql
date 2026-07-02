ALTER TABLE brand_profile
  ADD COLUMN IF NOT EXISTS logo_file_id BIGINT,
  ADD COLUMN IF NOT EXISTS logo_url VARCHAR(512);

CREATE INDEX IF NOT EXISTS idx_brand_profile_logo_file
  ON brand_profile (logo_file_id)
  WHERE deleted = 0;
