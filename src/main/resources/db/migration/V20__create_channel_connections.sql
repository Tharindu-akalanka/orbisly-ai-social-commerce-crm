CREATE TABLE channel_connections (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    provider VARCHAR(32) NOT NULL,
    external_account_id VARCHAR(255) NOT NULL,
    credential_reference VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    live_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_channel_connection_account UNIQUE (tenant_id, provider, external_account_id)
);

CREATE INDEX idx_channel_connections_tenant ON channel_connections(tenant_id, provider, status);
