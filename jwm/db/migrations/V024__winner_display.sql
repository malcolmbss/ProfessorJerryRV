-- Keep the public view free of raw contact details. Apply the new disclosure
-- only to tickets entered after acceptance, even for returning participants.
CREATE OR REPLACE VIEW giveaway.public_results AS
SELECT w.draw_date, w.kind,
       CASE WHEN c.publicity AND btrim(c.name) ~ '^[[:alpha:]][[:alpha:]''-]*([[:space:]]+[[:alpha:]][[:alpha:]''.-]*)+$'
            THEN split_part(regexp_replace(btrim(c.name),'[[:space:]]+',' ','g'),' ',1)
                 || ' ' || upper(left(regexp_replace(btrim(c.name),'^.*[[:space:]]',''),1)) || '.'
            WHEN EXISTS (
                SELECT FROM giveaway.rules_acceptance r
                WHERE r.account_id=w.account_id AND r.accepted_at <= e.entered_at
                  AND r.version IN ('learn-win-2027-2','learn-win-staging-3')
            ) AND a.email ~ '^[A-Za-z0-9][^@]*@[^@]+[.][A-Za-z]{2,63}$'
            THEN upper(left(a.email,1)) || '****@******.' || lower(substring(a.email from '[^.]+$'))
            ELSE 'Winner #' || w.id END AS display_name,
       coalesce(c.prize, CASE w.kind WHEN 'Weekly' THEN 'Choice of RV accessory'
                              WHEN 'Monthly' THEN 'Personalized campsite plaque'
                              ELSE 'Custom RV miniature' END) AS prize,
       CASE WHEN w.shipped_at IS NOT NULL THEN 'Shipped'
            WHEN c.winner_id IS NOT NULL THEN 'Claimed'
            ELSE 'Awaiting claim' END AS prize_status
FROM giveaway.winner w
JOIN giveaway.entry e USING (account_id,entry_day)
JOIN id_manager.account a USING (account_id)
LEFT JOIN giveaway.claim c ON c.winner_id=w.id
WHERE w.replaced_reason IS NULL;
