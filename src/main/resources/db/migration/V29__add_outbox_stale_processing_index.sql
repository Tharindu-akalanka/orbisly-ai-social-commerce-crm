CREATE INDEX idx_outbox_stale_processing ON outbox_events(status, locked_at)
    WHERE status = 'PROCESSING';
