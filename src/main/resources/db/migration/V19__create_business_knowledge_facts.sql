CREATE TABLE business_knowledge_facts (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    category VARCHAR(64) NOT NULL,
    fact_key VARCHAR(160) NOT NULL,
    fact_value TEXT NOT NULL,
    language VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_knowledge_facts_tenant_status ON business_knowledge_facts(tenant_id, status, category);
CREATE INDEX idx_knowledge_facts_tenant_language ON business_knowledge_facts(tenant_id, language);
