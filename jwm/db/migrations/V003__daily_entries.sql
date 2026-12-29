CREATE SCHEMA giveaway;
CREATE TABLE giveaway.entry (
    account_id bigint NOT NULL REFERENCES id_manager.account(account_id),
    entered_at timestamptz NOT NULL DEFAULT statement_timestamp(),
    entry_day date GENERATED ALWAYS AS ((entered_at AT TIME ZONE 'America/Chicago')::date) STORED,
    topic_token text NOT NULL CHECK (topic_token ~ '^[0-9a-f]{16}$'),
    PRIMARY KEY (entry_day, account_id)
);

DO $$
BEGIN
    EXECUTE format('GRANT USAGE ON SCHEMA giveaway TO %I', current_database() || '_app');
    EXECUTE format('GRANT INSERT (account_id, topic_token) ON giveaway.entry TO %I',
                   current_database() || '_app');
END $$;
