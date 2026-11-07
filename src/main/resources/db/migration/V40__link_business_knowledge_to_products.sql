ALTER TABLE catalog_products ADD CONSTRAINT uq_catalog_products_tenant_id UNIQUE (tenant_id, id);

ALTER TABLE business_knowledge_facts ADD COLUMN product_id UUID;
ALTER TABLE business_knowledge_facts
    ADD CONSTRAINT fk_knowledge_fact_product_tenant
    FOREIGN KEY (tenant_id, product_id) REFERENCES catalog_products (tenant_id, id);

CREATE INDEX idx_knowledge_facts_product_active
    ON business_knowledge_facts (tenant_id, product_id, status, language, updated_at DESC);
