ALTER TABLE conversations ADD COLUMN labels JSONB NOT NULL DEFAULT '[]'::jsonb;

CREATE TABLE conversation_notes (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL REFERENCES tenants(id),
    conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    author_id UUID REFERENCES app_users(id),
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_conversation_notes_tenant_conversation
    ON conversation_notes(tenant_id, conversation_id, created_at ASC);
