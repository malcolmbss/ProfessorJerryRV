-- Include earlier calendar months only when the entry ledger contains data.
CREATE OR REPLACE VIEW giveaway.periods AS
WITH clock AS (SELECT (now() AT TIME ZONE 'America/Chicago')::date AS today),
starts AS (
    -- Include early entries without changing the Central date or daily uniqueness.
    SELECT 'Weekly' AS kind, date '2026-12-31' AS first_day, date '2027-01-11' AS draw_date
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
    FROM clock, generate_series(timestamp '2026-12-01',greatest(today,date '2027-01-01')::timestamp,interval '1 month') d
    UNION ALL
    SELECT DISTINCT 'Monthly', month_start, (month_start + interval '1 month')::date
    FROM (
        SELECT date_trunc('month',entry_day::timestamp)::date AS month_start
        FROM giveaway.entry WHERE entry_day < date '2026-12-01'
    ) earlier_months
    UNION ALL
    SELECT 'Grand',d::date,(d+interval '3 months')::date
    FROM clock, generate_series(timestamp '2026-10-01',greatest(today,date '2027-01-01')::timestamp,interval '3 months') d
)
SELECT kind,first_day,draw_date,draw_date <= today AS closed FROM starts CROSS JOIN clock
WHERE draw_date <> date '2027-01-01' OR EXISTS (
    SELECT FROM giveaway.entry WHERE entry_day >= first_day AND entry_day < date '2026-12-31'
);

-- Use January 1 for eligibility only. Preserve actual ticket keys.
CREATE OR REPLACE VIEW giveaway.tickets AS
SELECT p.kind,p.draw_date,e.account_id,e.entry_day,e.topic_token
FROM giveaway.periods p JOIN giveaway.entry e ON CASE WHEN e.entry_day = date '2026-12-31' THEN date '2027-01-01' ELSE e.entry_day END BETWEEN p.first_day AND p.draw_date - 1
JOIN id_manager.account a USING(account_id)
WHERE a.disabled_at IS NULL AND a.email_verified_at IS NOT NULL
AND NOT EXISTS (SELECT FROM giveaway.administrators r WHERE r.account_id=e.account_id)
AND NOT EXISTS (
    SELECT FROM giveaway.winner w WHERE w.account_id=e.account_id AND w.kind=p.kind AND
    (w.draw_date=p.draw_date OR (p.kind <> 'Monthly' AND w.replaced_reason IS NULL AND
        date_trunc(CASE p.kind WHEN 'Weekly' THEN 'quarter' ELSE 'year' END,(w.draw_date-1)::timestamp)
        =date_trunc(CASE p.kind WHEN 'Weekly' THEN 'quarter' ELSE 'year' END,(p.draw_date-1)::timestamp)))
);

CREATE OR REPLACE VIEW giveaway.entry_status AS
WITH calendar AS (
    SELECT (now() AT TIME ZONE 'America/Chicago')::date AS today
), periods AS (
    SELECT today, (SELECT first_day FROM giveaway.periods WHERE kind='Weekly' AND NOT closed) AS week_start,
           date_trunc('quarter', today::timestamp)::date AS quarter_start FROM calendar
)
SELECT account_id, bool_or(entry_day = today) AS entered_today,
       count(*) FILTER (WHERE entry_day >= week_start) AS weekly_entries,
       count(*) FILTER (WHERE entry_day >= CASE WHEN quarter_start = date '2027-01-01' THEN date '2026-12-31' ELSE quarter_start END) AS grand_entries,
       count(*) FILTER (WHERE entry_day >= CASE WHEN today BETWEEN date '2027-01-01' AND date '2027-01-31' THEN date '2026-12-31' ELSE date_trunc('month',today::timestamp)::date END) AS monthly_entries
FROM giveaway.entry CROSS JOIN periods
WHERE entry_day BETWEEN least(week_start, CASE WHEN quarter_start = date '2027-01-01' THEN date '2026-12-31' ELSE quarter_start END) AND today
GROUP BY account_id;
