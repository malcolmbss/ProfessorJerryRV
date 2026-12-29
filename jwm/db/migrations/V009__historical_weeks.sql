-- Include a closed week before the regular calendar only when it has entries.
CREATE OR REPLACE VIEW giveaway.periods AS
WITH clock AS (SELECT (now() AT TIME ZONE 'America/Chicago')::date AS today),
starts AS (
    SELECT 'Weekly' AS kind, d::date AS first_day, d::date+7 AS draw_date
    FROM clock, generate_series(timestamp '2026-12-28',today::timestamp,interval '7 days') d
    UNION ALL
    SELECT DISTINCT 'Weekly', monday, monday+7
    FROM (
        SELECT date_trunc('week',entry_day::timestamp)::date AS monday
        FROM giveaway.entry WHERE entry_day < date '2026-12-28'
    ) earlier
    UNION ALL
    SELECT 'Grand',d::date,(d+interval '3 months')::date
    FROM clock, generate_series(timestamp '2026-10-01',today::timestamp,interval '3 months') d
)
SELECT kind,first_day,draw_date,draw_date <= today AS closed FROM starts CROSS JOIN clock;
