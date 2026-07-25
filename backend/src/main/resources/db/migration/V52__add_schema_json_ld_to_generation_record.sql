-- Add schema_json_ld column to ai_generation_record table for GEO Schema.org markup
ALTER TABLE ai_generation_record
    ADD COLUMN IF NOT EXISTS schema_json_ld TEXT;
