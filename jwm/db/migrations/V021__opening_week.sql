-- Include earlier calendar months only when the entry ledger contains data.
CREATE OR REPLACE VIEW giveaway.periods AS
WITH clock AS (SELECT (now() AT TIME ZONE 'America/Chicago')::date AS today),
starts AS (
    -- Extend the holiday opening weekend through the first full week.
    SELECT 'Weekly' AS kind, date '2027-01-01' AS first_day, date '2027-01-11' AS draw_date
    UNION ALL
    SELECT 'Weekly', d::date, d::date+7
    FROM clock, generate_series(timestamp '2027-01-11',today::timestamp,interval '7 days') d
    UNION ALL
    SELECT DISTINCT 'Weekly', monday, monday+7
    FROM (
        SELECT date_trunc('week',entry_day::timestamp)::date AS monday
        FROM giveaway.entry WHERE entry_day < date '2026-12-28'
    ) earlier
    UNION ALL
    SELECT 'Monthly',d::date,(d+interval '1 month')::date
    FROM clock, generate_series(timestamp '2026-12-01',today::timestamp,interval '1 month') d
    UNION ALL
    SELECT DISTINCT 'Monthly', month_start, (month_start + interval '1 month')::date
    FROM (
        SELECT date_trunc('month',entry_day::timestamp)::date AS month_start
        FROM giveaway.entry WHERE entry_day < date '2026-12-01'
    ) earlier_months
    UNION ALL
    SELECT 'Grand',d::date,(d+interval '3 months')::date
    FROM clock, generate_series(timestamp '2026-10-01',today::timestamp,interval '3 months') d
)
SELECT kind,first_day,draw_date,draw_date <= today AS closed FROM starts CROSS JOIN clock;

CREATE OR REPLACE VIEW giveaway.entry_status AS
WITH calendar AS (
    SELECT (now() AT TIME ZONE 'America/Chicago')::date AS today
), periods AS (
    SELECT today, (SELECT first_day FROM giveaway.periods WHERE kind='Weekly' AND NOT closed) AS week_start,
           date_trunc('quarter', today::timestamp)::date AS quarter_start FROM calendar
)
SELECT account_id, bool_or(entry_day = today) AS entered_today,
       count(*) FILTER (WHERE entry_day >= week_start) AS weekly_entries,
       count(*) FILTER (WHERE entry_day >= quarter_start) AS grand_entries,
       count(*) FILTER (WHERE entry_day >= date_trunc('month',today::timestamp)::date) AS monthly_entries
FROM giveaway.entry CROSS JOIN periods
WHERE entry_day BETWEEN least(week_start, quarter_start) AND today
GROUP BY account_id;
