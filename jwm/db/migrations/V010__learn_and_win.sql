-- Keep contact, fulfillment and internal selection details out of public results.
CREATE VIEW giveaway.public_results AS
SELECT w.draw_date, w.kind,
       CASE WHEN c.winner_id IS NULL THEN 'Awaiting confirmation'
            WHEN c.publicity AND btrim(c.name) ~ '^[[:alpha:]][[:alpha:]''-]*([[:space:]]+[[:alpha:]][[:alpha:]''.-]*)+$'
            THEN split_part(regexp_replace(btrim(c.name),'[[:space:]]+',' ','g'),' ',1)
                 || ' ' || upper(left(regexp_replace(btrim(c.name),'^.*[[:space:]]',''),1)) || '.'
            ELSE 'Name withheld' END AS display_name,
       coalesce(c.prize, CASE w.kind WHEN 'Weekly' THEN 'Choice of RV accessory'
                              ELSE 'Custom RV miniature' END) AS prize
FROM giveaway.winner w LEFT JOIN giveaway.claim c ON c.winner_id=w.id
WHERE w.replaced_reason IS NULL;

CREATE TABLE giveaway.rules_acceptance (
    account_id bigint REFERENCES id_manager.account,
    version text NOT NULL,
    accepted_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (account_id,version)
);
DO $$
BEGIN
    EXECUTE format('GRANT SELECT ON giveaway.public_results TO %I', current_database() || '_app');
    EXECUTE format('GRANT SELECT, INSERT ON giveaway.rules_acceptance TO %I', current_database() || '_app');
END $$;
