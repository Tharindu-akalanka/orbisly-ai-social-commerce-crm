CREATE TABLE tenants (
    id UUID PRIMARY KEY,
    business_name VARCHAR(160) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_tenants_status ON tenants (status);
