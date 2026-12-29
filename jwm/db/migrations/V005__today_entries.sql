CREATE VIEW giveaway.today_entries AS
    SELECT account_id FROM giveaway.entry
    WHERE entry_day = (statement_timestamp() AT TIME ZONE 'America/Chicago')::date;

DO $$
BEGIN
    EXECUTE format('GRANT SELECT ON giveaway.today_entries TO %I', current_database() || '_app');
END $$;
