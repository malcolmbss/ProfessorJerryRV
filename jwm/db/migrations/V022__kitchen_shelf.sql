INSERT INTO giveaway.prize(name,kind) VALUES ('Kitchen Cabinet Shelf Organizer','Weekly');

-- PostgreSQL assigned the original two-column check its own name in V020.
DO $$
DECLARE
    old_check name;
BEGIN
    SELECT c.conname INTO STRICT old_check
    FROM pg_constraint c
    WHERE c.conrelid = 'giveaway.claim'::regclass AND c.contype = 'c'
      AND (SELECT array_agg(a.attname::text ORDER BY a.attname)
           FROM pg_attribute a
           WHERE a.attrelid = c.conrelid AND a.attnum = ANY(c.conkey))
          = ARRAY['prize','shelf_color']
      AND pg_get_constraintdef(c.oid) LIKE '%shelf_color IS NULL%prize = ''Shelf''%';
    EXECUTE format('ALTER TABLE giveaway.claim DROP CONSTRAINT %I', old_check);
END $$;

ALTER TABLE giveaway.claim ADD CONSTRAINT claim_shelf_color_check
    CHECK (shelf_color IS NULL OR prize IN ('Shelf','Kitchen Cabinet Shelf Organizer'));
