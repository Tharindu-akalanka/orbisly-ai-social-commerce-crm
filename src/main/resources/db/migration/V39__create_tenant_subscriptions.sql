CREATE TABLE tenant_subscriptions (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL UNIQUE REFERENCES tenants(id),
    plan_code VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    base_amount_minor BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL,
    billing_day INTEGER NOT NULL,
    next_billing_period VARCHAR(7),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
