-- Allow article_knowledge_usage to be recorded at generation time before an article is saved.
ALTER TABLE article_knowledge_usage ALTER COLUMN article_id DROP NOT NULL;
