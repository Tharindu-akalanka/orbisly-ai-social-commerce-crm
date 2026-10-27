CREATE TABLE session_tokens (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES app_users(id),
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    revoked_at TIMESTAMPTZ
);
CREATE INDEX idx_session_tokens_user_id ON session_tokens (user_id);
CREATE INDEX idx_session_tokens_expiry ON session_tokens (expires_at);
