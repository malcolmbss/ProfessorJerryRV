ALTER TABLE giveaway.notification
    ADD COLUMN send_enabled boolean NOT NULL DEFAULT false,
    ADD COLUMN sent_at timestamptz,
    ADD COLUMN attempts integer NOT NULL DEFAULT 0,
    ADD COLUMN last_attempt timestamptz;
CREATE INDEX notification_pending ON giveaway.notification(due_at)
    WHERE send_enabled AND sent_at IS NULL;
DO $$
BEGIN
    EXECUTE format('GRANT UPDATE(sent_at,attempts,last_attempt) ON giveaway.notification TO %I',
                   current_database() || '_app');
END $$;
