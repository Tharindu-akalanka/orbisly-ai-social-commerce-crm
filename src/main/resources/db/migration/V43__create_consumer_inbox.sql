CREATE TABLE consumer_inbox (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    event_id UUID NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(32) NOT NULL,
    received_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ,
    CONSTRAINT uq_consumer_inbox_event UNIQUE (tenant_id, event_id),
    CONSTRAINT ck_consumer_inbox_status CHECK (status IN ('PROCESSING', 'PROCESSED'))
);

CREATE INDEX idx_consumer_inbox_tenant_received ON consumer_inbox(tenant_id, received_at DESC);

ALTER TABLE consumer_inbox ENABLE ROW LEVEL SECURITY;
ALTER TABLE consumer_inbox FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON consumer_inbox
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
