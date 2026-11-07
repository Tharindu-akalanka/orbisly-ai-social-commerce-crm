ALTER TABLE sales_orders
    ADD COLUMN confirmed_at TIMESTAMPTZ,
    ADD COLUMN tracking_number VARCHAR(160),
    ADD COLUMN courier_name VARCHAR(160),
    ADD COLUMN handed_over_at TIMESTAMPTZ,
    ADD COLUMN delivered_at TIMESTAMPTZ,
    ADD COLUMN not_delivered_at TIMESTAMPTZ,
    ADD COLUMN delivery_follow_up_at TIMESTAMPTZ,
    ADD COLUMN delivery_follow_up_queued_at TIMESTAMPTZ;
CREATE INDEX idx_orders_tenant_stage_created ON sales_orders (tenant_id, status, created_at DESC);
CREATE INDEX idx_orders_tenant_handover ON sales_orders (tenant_id, handed_over_at DESC);
CREATE INDEX idx_orders_tenant_delivery ON sales_orders (tenant_id, delivered_at DESC);
CREATE INDEX idx_orders_follow_up_due ON sales_orders (tenant_id, delivery_follow_up_at)
    WHERE status = 'HANDED_TO_DELIVERY' AND delivery_follow_up_queued_at IS NULL;
-- Historical confirmation timestamps are intentionally left unknown rather than invented.
