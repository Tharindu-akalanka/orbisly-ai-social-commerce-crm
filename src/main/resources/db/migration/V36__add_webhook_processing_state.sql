ALTER TABLE webhook_inbox ADD COLUMN last_error TEXT;
ALTER TABLE webhook_inbox ADD COLUMN locked_at TIMESTAMPTZ;

CREATE INDEX idx_webhook_inbox_processing ON webhook_inbox(status, locked_at)
    WHERE status = 'PROCESSING';
