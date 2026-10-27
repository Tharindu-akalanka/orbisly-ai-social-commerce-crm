CREATE TABLE data_rights_requests (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    request_type VARCHAR(32) NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    reason TEXT,
    status VARCHAR(32) NOT NULL,
    legal_hold BOOLEAN NOT NULL DEFAULT FALSE,
    requested_by UUID REFERENCES app_users(id),
    created_at TIMESTAMPTZ NOT NULL,
    completed_at TIMESTAMPTZ,
    CONSTRAINT uq_data_rights_request_key UNIQUE (tenant_id, idempotency_key)
);

CREATE INDEX idx_data_rights_tenant_created ON data_rights_requests(tenant_id, created_at DESC);
