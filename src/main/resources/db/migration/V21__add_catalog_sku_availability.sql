ALTER TABLE catalog_products ADD COLUMN sku VARCHAR(120);
ALTER TABLE catalog_products ADD COLUMN availability_status VARCHAR(32) NOT NULL DEFAULT 'IN_STOCK';
CREATE UNIQUE INDEX uq_catalog_products_tenant_sku ON catalog_products(tenant_id, sku) WHERE sku IS NOT NULL;
