CREATE TABLE IF NOT EXISTS enterprise_certification (
    id BIGINT PRIMARY KEY,
    tenant_id BIGINT NOT NULL,
    company_name VARCHAR(128) NOT NULL,
    unified_social_credit_code VARCHAR(18) NOT NULL,
    legal_representative VARCHAR(64) NOT NULL,
    enterprise_type VARCHAR(64) NOT NULL,
    registered_capital VARCHAR(64),
    established_date DATE NOT NULL,
    registered_address VARCHAR(255) NOT NULL,
    business_scope TEXT NOT NULL,
    registration_authority VARCHAR(128) NOT NULL,
    license_file_id BIGINT NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    submitted_by BIGINT NOT NULL,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    reviewed_by BIGINT,
    reviewed_at TIMESTAMPTZ,
    reject_reason VARCHAR(500),
    deleted SMALLINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uk_enterprise_certification_tenant UNIQUE (tenant_id),
    CONSTRAINT fk_enterprise_certification_tenant
      FOREIGN KEY (tenant_id) REFERENCES tenant(id) ON DELETE RESTRICT,
    CONSTRAINT fk_enterprise_certification_license
      FOREIGN KEY (license_file_id) REFERENCES file_record(id) ON DELETE RESTRICT,
    CONSTRAINT ck_enterprise_certification_status
      CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE INDEX IF NOT EXISTS idx_enterprise_certification_status
  ON enterprise_certification(status);

CREATE INDEX IF NOT EXISTS idx_enterprise_certification_submitted_at
  ON enterprise_certification(submitted_at DESC);
