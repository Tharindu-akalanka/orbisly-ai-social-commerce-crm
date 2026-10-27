CREATE TABLE customer_channel_identities (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE CASCADE,
    channel VARCHAR(32) NOT NULL,
    external_identity_id VARCHAR(255) NOT NULL,
    display_name VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_customer_channel_identity UNIQUE (tenant_id, channel, external_identity_id)
);

CREATE INDEX idx_channel_identity_customer ON customer_channel_identities(tenant_id, customer_id, channel);
