ALTER TABLE customers ADD COLUMN communication_preferences JSONB NOT NULL DEFAULT '{}'::jsonb;
