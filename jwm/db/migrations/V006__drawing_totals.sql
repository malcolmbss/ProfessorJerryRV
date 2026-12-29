-- Keep the daily limit and both drawings on the same Central calendar date.
CREATE VIEW giveaway.entry_status AS
WITH calendar AS (
    SELECT (statement_timestamp() AT TIME ZONE 'America/Chicago')::date AS today
), periods AS (
    SELECT today, today - extract(dow FROM today)::integer AS sunday,
           date_trunc('quarter', today::timestamp)::date AS quarter_start
    FROM calendar
)
SELECT account_id, bool_or(entry_day = today) AS entered_today,
       count(*) FILTER (WHERE entry_day >= sunday) AS weekly_entries,
       count(*) FILTER (WHERE entry_day >= quarter_start) AS grand_entries
FROM giveaway.entry CROSS JOIN periods
WHERE entry_day BETWEEN least(sunday, quarter_start) AND today
GROUP BY account_id;

DO $$
BEGIN
    EXECUTE format('GRANT SELECT ON giveaway.entry_status TO %I', current_database() || '_app');
END $$;
