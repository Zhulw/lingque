-- 扩展品牌知识项元数据：标签、来源链接、版本、引用次数
ALTER TABLE brand_knowledge_item
    ADD COLUMN IF NOT EXISTS tags VARCHAR(500),
    ADD COLUMN IF NOT EXISTS source_url VARCHAR(1000),
    ADD COLUMN IF NOT EXISTS version INT NOT NULL DEFAULT 1,
    ADD COLUMN IF NOT EXISTS citation_count INT NOT NULL DEFAULT 0;
