ALTER TABLE customers ADD COLUMN tags JSONB NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE customers ADD COLUMN assigned_user_id UUID REFERENCES app_users(id);
CREATE INDEX idx_customers_tenant_assignee ON customers(tenant_id, assigned_user_id);
