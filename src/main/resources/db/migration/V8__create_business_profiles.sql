CREATE TABLE business_profiles (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL UNIQUE REFERENCES tenants(id),
    business_name VARCHAR(160) NOT NULL,
    description VARCHAR(2000),
    supported_languages JSONB NOT NULL DEFAULT '["en"]'::jsonb,
    reply_tone VARCHAR(32) NOT NULL,
    custom_rules JSONB NOT NULL DEFAULT '{}'::jsonb,
    enabled_actions JSONB NOT NULL DEFAULT '[]'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL
);
