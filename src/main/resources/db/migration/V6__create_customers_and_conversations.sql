CREATE TABLE customers (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    display_name VARCHAR(160) NOT NULL,
    email VARCHAR(254),
    phone VARCHAR(32),
    preferred_language VARCHAR(16) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_customers_tenant_created ON customers (tenant_id, created_at DESC);

CREATE TABLE conversations (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    customer_id UUID NOT NULL REFERENCES customers(id),
    channel VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    last_message_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_conversations_tenant_created ON conversations (tenant_id, created_at DESC);
CREATE INDEX idx_conversations_customer ON conversations (customer_id);
