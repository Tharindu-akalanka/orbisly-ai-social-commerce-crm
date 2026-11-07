CREATE TABLE business_learning_sessions (
    tenant_id UUID PRIMARY KEY REFERENCES tenants(id),
    language VARCHAR(16) NOT NULL CHECK (language IN ('en', 'si')),
    transcript JSONB NOT NULL DEFAULT '[]'::jsonb,
    pending_facts JSONB NOT NULL DEFAULT '[]'::jsonb,
    version BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (jsonb_typeof(transcript) = 'array'),
    CHECK (jsonb_typeof(pending_facts) = 'array')
);
ALTER TABLE business_learning_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE business_learning_sessions FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON business_learning_sessions
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
