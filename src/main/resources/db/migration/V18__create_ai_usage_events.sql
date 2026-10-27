CREATE TABLE ai_usage_events (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    conversation_id UUID,
    provider VARCHAR(64) NOT NULL,
    model VARCHAR(128) NOT NULL,
    input_units BIGINT NOT NULL CHECK (input_units >= 0),
    output_units BIGINT NOT NULL CHECK (output_units >= 0),
    cost_minor BIGINT NOT NULL CHECK (cost_minor >= 0),
    currency VARCHAR(3) NOT NULL,
    status VARCHAR(32) NOT NULL,
    knowledge_version VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_ai_usage_tenant_created ON ai_usage_events(tenant_id, created_at DESC);
CREATE INDEX idx_ai_usage_conversation ON ai_usage_events(conversation_id, created_at DESC);
