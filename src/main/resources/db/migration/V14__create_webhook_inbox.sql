CREATE TABLE webhook_inbox (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    channel VARCHAR(32) NOT NULL,
    external_event_id VARCHAR(255) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(32) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    received_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ,
    CONSTRAINT uq_webhook_event UNIQUE (tenant_id, channel, external_event_id)
);

CREATE INDEX idx_webhook_inbox_pending ON webhook_inbox(status, received_at);
CREATE INDEX idx_webhook_inbox_tenant_received ON webhook_inbox(tenant_id, received_at DESC);
