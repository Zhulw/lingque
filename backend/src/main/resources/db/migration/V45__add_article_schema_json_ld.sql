-- V45: 为文章增加 Schema JSON-LD 字段，支持将生成的结构化数据直接绑定到文章
ALTER TABLE article ADD COLUMN IF NOT EXISTS schema_json_ld TEXT;
