CREATE TABLE conversation_messages (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    channel VARCHAR(32) NOT NULL,
    direction VARCHAR(16) NOT NULL,
    message_type VARCHAR(32) NOT NULL,
    body TEXT,
    attachment_metadata JSONB NOT NULL DEFAULT '[]'::jsonb,
    external_message_id VARCHAR(255),
    delivery_status VARCHAR(32) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_message_external_id UNIQUE (tenant_id, channel, external_message_id),
    CONSTRAINT chk_message_body_or_attachment CHECK (body IS NOT NULL OR attachment_metadata <> '[]'::jsonb)
);

CREATE INDEX idx_messages_conversation_created ON conversation_messages(conversation_id, created_at ASC);
CREATE INDEX idx_messages_tenant_external ON conversation_messages(tenant_id, external_message_id);
