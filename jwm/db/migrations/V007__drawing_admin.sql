CREATE TABLE id_manager.role (name text PRIMARY KEY);
INSERT INTO id_manager.role VALUES ('GIVEAWAY_ADMIN');
CREATE TABLE id_manager.account_role (
    account_id bigint REFERENCES id_manager.account,
    role_name text REFERENCES id_manager.role,
    PRIMARY KEY (account_id,role_name)
);
CREATE VIEW giveaway.administrators AS
    SELECT account_id FROM id_manager.account_role WHERE role_name='GIVEAWAY_ADMIN';

CREATE OR REPLACE VIEW giveaway.entry_status AS
WITH calendar AS (
    SELECT (statement_timestamp() AT TIME ZONE 'America/Chicago')::date AS today
), periods AS (
    SELECT today, date_trunc('week',today::timestamp)::date AS monday,
           date_trunc('quarter', today::timestamp)::date AS quarter_start FROM calendar
)
SELECT account_id, bool_or(entry_day = today) AS entered_today,
       count(*) FILTER (WHERE entry_day >= monday) AS weekly_entries,
       count(*) FILTER (WHERE entry_day >= quarter_start) AS grand_entries
FROM giveaway.entry CROSS JOIN periods
WHERE entry_day BETWEEN least(monday, quarter_start) AND today
GROUP BY account_id;

CREATE TABLE giveaway.prize (name text PRIMARY KEY, kind text NOT NULL CHECK(kind IN ('Weekly','Grand')));
INSERT INTO giveaway.prize VALUES ('Shelf','Weekly'),('Hangers','Weekly'),
    ('Cabinet handle trash bin','Weekly'),('Custom RV miniature','Grand');
CREATE TABLE giveaway.winner (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind text NOT NULL CHECK(kind IN ('Weekly','Grand')),
    draw_date date NOT NULL,
    account_id bigint NOT NULL,
    entry_day date NOT NULL,
    FOREIGN KEY(entry_day,account_id) REFERENCES giveaway.entry,
    selected_at timestamptz NOT NULL DEFAULT now(),
    selected_by bigint NOT NULL REFERENCES id_manager.account,
    ticket_count integer NOT NULL CHECK(ticket_count > 0),
    participant_count integer NOT NULL,
    winner_entries integer NOT NULL,
    notified_at timestamptz,
    replaced_reason text,
    shipped_at timestamptz,
    UNIQUE(kind,draw_date,account_id)
);
CREATE UNIQUE INDEX one_active_winner ON giveaway.winner(kind,draw_date) WHERE replaced_reason IS NULL;
CREATE TABLE giveaway.claim (
    winner_id bigint PRIMARY KEY REFERENCES giveaway.winner,
    claimed_at timestamptz NOT NULL DEFAULT now(),
    name text NOT NULL,
    address text NOT NULL,
    prize text NOT NULL REFERENCES giveaway.prize,
    details text NOT NULL,
    photo_link text,
    publicity boolean NOT NULL
);
CREATE TABLE giveaway.audit_log (
    winner_id bigint NOT NULL REFERENCES giveaway.winner,
    actor bigint NOT NULL REFERENCES id_manager.account,
    event text NOT NULL,
    recorded_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
-- One row per scheduled message. Staging renders a preview without sending prize notices.
CREATE TABLE giveaway.notification (
    winner_id bigint REFERENCES giveaway.winner,
    day_offset integer CHECK(day_offset IN (0,3,6)),
    due_at timestamptz NOT NULL,
    PRIMARY KEY(winner_id,day_offset)
);
CREATE VIEW giveaway.periods AS
WITH clock AS (SELECT (now() AT TIME ZONE 'America/Chicago')::date AS today),
starts AS (
    SELECT 'Weekly' AS kind, d::date AS first_day, d::date+7 AS draw_date
    FROM clock, generate_series(timestamp '2026-12-28',today::timestamp,interval '7 days') d
    UNION ALL
    SELECT 'Grand',d::date,(d+interval '3 months')::date
    FROM clock, generate_series(timestamp '2026-10-01',today::timestamp,interval '3 months') d
)
SELECT kind,first_day,draw_date,draw_date <= today AS closed FROM starts CROSS JOIN clock;

-- The period's final entry day determines the applicable repeat-win restriction.
CREATE VIEW giveaway.tickets AS
SELECT p.kind,p.draw_date,e.account_id,e.entry_day,e.topic_token
FROM giveaway.periods p JOIN giveaway.entry e ON e.entry_day >= p.first_day AND e.entry_day < p.draw_date
JOIN id_manager.account a USING(account_id)
WHERE a.disabled_at IS NULL AND a.email_verified_at IS NOT NULL
AND NOT EXISTS (SELECT FROM giveaway.administrators r WHERE r.account_id=e.account_id)
AND NOT EXISTS (
    SELECT FROM giveaway.winner w WHERE w.account_id=e.account_id AND w.kind=p.kind AND
    (w.draw_date=p.draw_date OR (w.replaced_reason IS NULL AND
        date_trunc(CASE p.kind WHEN 'Weekly' THEN 'quarter' ELSE 'year' END,(w.draw_date-1)::timestamp)
        =date_trunc(CASE p.kind WHEN 'Weekly' THEN 'quarter' ELSE 'year' END,(p.draw_date-1)::timestamp)))
);

DO $$
DECLARE app text := current_database() || '_app';
BEGIN
    EXECUTE format('GRANT SELECT ON giveaway.administrators, giveaway.prize, giveaway.periods,
        giveaway.tickets, giveaway.entry TO %I',app);
    EXECUTE format('GRANT SELECT, INSERT ON giveaway.winner, giveaway.claim, giveaway.audit_log,
        giveaway.notification TO %I',app);
    EXECUTE format('GRANT UPDATE(notified_at, replaced_reason, shipped_at) ON giveaway.winner TO %I',app);
END $$;
