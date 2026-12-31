ALTER TABLE giveaway.prize DROP CONSTRAINT prize_kind_check,
    ADD CONSTRAINT prize_kind_check CHECK (kind IN ('Weekly','Monthly','Grand'));
ALTER TABLE giveaway.winner DROP CONSTRAINT winner_kind_check,
    ADD CONSTRAINT winner_kind_check CHECK (kind IN ('Weekly','Monthly','Grand'));
INSERT INTO giveaway.prize(name,kind) VALUES ('Personalized campsite plaque','Monthly');
ALTER TABLE giveaway.claim ADD COLUMN plaque_wording text;

CREATE OR REPLACE VIEW giveaway.entry_status AS
WITH calendar AS (
    SELECT (statement_timestamp() AT TIME ZONE 'America/Chicago')::date AS today
), periods AS (
    SELECT today, date_trunc('week',today::timestamp)::date AS monday,
           date_trunc('quarter', today::timestamp)::date AS quarter_start FROM calendar
)
SELECT account_id, bool_or(entry_day = today) AS entered_today,
       count(*) FILTER (WHERE entry_day >= monday) AS weekly_entries,
       count(*) FILTER (WHERE entry_day >= quarter_start) AS grand_entries,
       count(*) FILTER (WHERE entry_day >= date_trunc('month',today::timestamp)::date) AS monthly_entries
FROM giveaway.entry CROSS JOIN periods
WHERE entry_day BETWEEN least(monday, quarter_start) AND today
GROUP BY account_id;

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
    SELECT 'Monthly',d::date,(d+interval '1 month')::date
    FROM clock, generate_series(timestamp '2026-12-01',today::timestamp,interval '1 month') d
    UNION ALL
    SELECT 'Grand',d::date,(d+interval '3 months')::date
    FROM clock, generate_series(timestamp '2026-10-01',today::timestamp,interval '3 months') d
)
SELECT kind,first_day,draw_date,draw_date <= today AS closed FROM starts CROSS JOIN clock;


CREATE OR REPLACE VIEW giveaway.tickets AS
SELECT p.kind,p.draw_date,e.account_id,e.entry_day,e.topic_token
FROM giveaway.periods p JOIN giveaway.entry e ON e.entry_day >= p.first_day AND e.entry_day < p.draw_date
JOIN id_manager.account a USING(account_id)
WHERE a.disabled_at IS NULL AND a.email_verified_at IS NOT NULL
AND NOT EXISTS (SELECT FROM giveaway.administrators r WHERE r.account_id=e.account_id)
AND NOT EXISTS (
    SELECT FROM giveaway.winner w WHERE w.account_id=e.account_id AND w.kind=p.kind AND
    (w.draw_date=p.draw_date OR (p.kind <> 'Monthly' AND w.replaced_reason IS NULL AND
        date_trunc(CASE p.kind WHEN 'Weekly' THEN 'quarter' ELSE 'year' END,(w.draw_date-1)::timestamp)
        =date_trunc(CASE p.kind WHEN 'Weekly' THEN 'quarter' ELSE 'year' END,(p.draw_date-1)::timestamp)))
);

-- Keep contact, fulfillment and internal selection details out of public results.
CREATE OR REPLACE VIEW giveaway.public_results AS
SELECT w.draw_date, w.kind,
       CASE WHEN c.winner_id IS NULL THEN 'Awaiting confirmation'
            WHEN c.publicity AND btrim(c.name) ~ '^[[:alpha:]][[:alpha:]''-]*([[:space:]]+[[:alpha:]][[:alpha:]''.-]*)+$'
            THEN split_part(regexp_replace(btrim(c.name),'[[:space:]]+',' ','g'),' ',1)
                 || ' ' || upper(left(regexp_replace(btrim(c.name),'^.*[[:space:]]',''),1)) || '.'
            ELSE 'Name withheld' END AS display_name,
       coalesce(c.prize, CASE w.kind WHEN 'Weekly' THEN 'Choice of RV accessory'
                              WHEN 'Monthly' THEN 'Personalized campsite plaque'
                              ELSE 'Custom RV miniature' END) AS prize
FROM giveaway.winner w LEFT JOIN giveaway.claim c ON c.winner_id=w.id
WHERE w.replaced_reason IS NULL;
