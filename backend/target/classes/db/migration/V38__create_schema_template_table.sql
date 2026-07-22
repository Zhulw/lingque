-- V38: Schema Markup 模板
CREATE TABLE IF NOT EXISTS schema_template (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(256),
    schema_type VARCHAR(64) NOT NULL,
    content TEXT,
    json_ld TEXT,
    is_valid BOOLEAN DEFAULT TRUE,
    validation_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    deleted SMALLINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_schema_template_tenant ON schema_template(tenant_id, schema_type, deleted);
