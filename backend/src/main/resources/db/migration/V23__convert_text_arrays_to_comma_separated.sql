-- Convert PostgreSQL TEXT[] columns to TEXT to align with Java entity String fields
-- and API DTOs that use comma-separated values.

-- article.tags
ALTER TABLE article
    ALTER COLUMN tags TYPE TEXT USING array_to_string(tags, ',');

-- article.keywords
ALTER TABLE article
    ALTER COLUMN keywords TYPE TEXT USING array_to_string(keywords, ',');

-- media_outlet.tags
ALTER TABLE media_outlet
    ALTER COLUMN tags TYPE TEXT USING array_to_string(tags, ',');

-- media_outlet.platforms
ALTER TABLE media_outlet
    ALTER COLUMN platforms TYPE TEXT USING array_to_string(platforms, ',');
