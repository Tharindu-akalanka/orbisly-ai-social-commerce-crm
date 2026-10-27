ALTER TABLE sales_order_items ADD COLUMN variant_id UUID REFERENCES product_variants(id);
ALTER TABLE sales_order_items ADD COLUMN variant_name VARCHAR(180);
CREATE INDEX idx_sales_order_items_variant ON sales_order_items(variant_id);
