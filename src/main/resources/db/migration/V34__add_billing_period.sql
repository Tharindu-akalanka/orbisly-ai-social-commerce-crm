ALTER TABLE billing_invoices ADD COLUMN billing_period VARCHAR(7);

CREATE UNIQUE INDEX uq_billing_invoice_period
    ON billing_invoices(tenant_id, invoice_type, billing_period)
    WHERE billing_period IS NOT NULL;
