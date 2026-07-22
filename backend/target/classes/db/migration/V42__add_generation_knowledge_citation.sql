-- 扩展 AI 生成记录：记录实际引用的品牌知识项 ID 列表
ALTER TABLE ai_generation_record
    ADD COLUMN IF NOT EXISTS cited_knowledge_ids TEXT;

CREATE INDEX IF NOT EXISTS idx_ai_generation_record_cited
    ON ai_generation_record (tenant_id, cited_knowledge_ids);

-- 确保文章知识引用关系表可以记录引用类型
ALTER TABLE article_knowledge_usage
    ALTER COLUMN article_id DROP NOT NULL;
