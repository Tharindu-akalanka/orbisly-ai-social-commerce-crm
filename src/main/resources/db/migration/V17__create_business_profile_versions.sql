CREATE TABLE business_profile_versions (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    version_number INTEGER NOT NULL,
    business_name VARCHAR(160) NOT NULL,
    description VARCHAR(2000),
    supported_languages JSONB NOT NULL,
    reply_tone VARCHAR(32) NOT NULL,
    custom_rules JSONB NOT NULL,
    enabled_actions JSONB NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_business_profile_version UNIQUE (tenant_id, version_number)
);

CREATE INDEX idx_business_profile_versions_tenant ON business_profile_versions(tenant_id, version_number DESC);
