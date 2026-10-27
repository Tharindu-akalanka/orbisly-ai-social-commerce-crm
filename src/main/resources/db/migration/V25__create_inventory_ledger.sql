CREATE TABLE inventory_balances (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    product_id UUID NOT NULL REFERENCES catalog_products(id),
    variant_id UUID REFERENCES product_variants(id),
    stock_key VARCHAR(300) NOT NULL,
    on_hand INTEGER NOT NULL CHECK (on_hand >= 0),
    reserved INTEGER NOT NULL CHECK (reserved >= 0),
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_inventory_stock_key UNIQUE (tenant_id, stock_key),
    CONSTRAINT chk_inventory_reserved CHECK (reserved <= on_hand)
);

CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    product_id UUID NOT NULL REFERENCES catalog_products(id),
    variant_id UUID REFERENCES product_variants(id),
    delta INTEGER NOT NULL,
    reason VARCHAR(100) NOT NULL,
    reference_id VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_inventory_movements_item ON inventory_movements(tenant_id, product_id, variant_id, created_at DESC);
