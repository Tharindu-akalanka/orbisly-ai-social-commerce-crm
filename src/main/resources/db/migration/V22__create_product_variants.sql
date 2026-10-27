CREATE TABLE product_variants (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    product_id UUID NOT NULL REFERENCES catalog_products(id) ON DELETE CASCADE,
    name VARCHAR(180) NOT NULL,
    sku VARCHAR(120) NOT NULL,
    price_minor BIGINT,
    availability_status VARCHAR(32) NOT NULL,
    custom_attributes JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_product_variant_tenant_sku UNIQUE (tenant_id, sku)
);

CREATE INDEX idx_product_variants_product ON product_variants(tenant_id, product_id, created_at DESC);
