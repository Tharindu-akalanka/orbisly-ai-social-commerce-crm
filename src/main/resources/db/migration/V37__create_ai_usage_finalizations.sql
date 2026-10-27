CREATE TABLE ai_usage_finalizations (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    billing_period VARCHAR(7) NOT NULL,
    input_units BIGINT NOT NULL,
    output_units BIGINT NOT NULL,
    total_units BIGINT NOT NULL,
    cost_minor BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    finalized_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_ai_usage_finalization_period UNIQUE (tenant_id, billing_period)
);
