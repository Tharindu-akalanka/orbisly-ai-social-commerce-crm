CREATE TABLE ai_tenant_controls (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL UNIQUE REFERENCES tenants(id),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    kill_switch BOOLEAN NOT NULL DEFAULT FALSE,
    monthly_unit_limit BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL
);
