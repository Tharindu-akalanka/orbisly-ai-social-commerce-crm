CREATE TABLE billing_event_inbox (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    invoice_id UUID NOT NULL REFERENCES billing_invoices(id),
    provider_event_id VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_billing_event_provider_id UNIQUE (tenant_id, provider_event_id)
);

CREATE INDEX idx_billing_event_invoice ON billing_event_inbox(tenant_id, invoice_id, created_at DESC);
