ALTER TABLE outbox_events ADD COLUMN last_error TEXT;
ALTER TABLE outbox_events ADD COLUMN locked_at TIMESTAMPTZ;

CREATE INDEX idx_outbox_processing ON outbox_events(status, available_at, created_at)
    WHERE status IN ('PENDING', 'RETRY');
