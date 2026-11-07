ALTER TABLE sales_orders ADD CONSTRAINT uq_sales_orders_review_identity UNIQUE (id, tenant_id, customer_id);
CREATE TABLE customer_reviews (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    customer_id UUID NOT NULL,
    order_id UUID NOT NULL,
    rating INTEGER CHECK (rating BETWEEN 1 AND 5),
    comment VARCHAR(4000) NOT NULL CHECK (length(trim(comment)) > 0),
    source VARCHAR(32) NOT NULL CHECK (source IN ('OWNER_RECORDED')),
    recorded_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_customer_review_order UNIQUE (tenant_id, order_id),
    CONSTRAINT fk_review_order_tenant_customer FOREIGN KEY (order_id, tenant_id, customer_id)
        REFERENCES sales_orders(id, tenant_id, customer_id)
);
CREATE INDEX idx_customer_reviews_customer ON customer_reviews (tenant_id, customer_id, recorded_at DESC);
ALTER TABLE customer_reviews ENABLE ROW LEVEL SECURITY;
ALTER TABLE customer_reviews FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_isolation ON customer_reviews
    USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
