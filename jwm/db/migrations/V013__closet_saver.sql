INSERT INTO giveaway.prize(name,kind) VALUES ('Closet-Saver Hanger','Weekly');
UPDATE giveaway.claim SET prize='Closet-Saver Hanger' WHERE prize='Hangers';
DELETE FROM giveaway.prize WHERE name='Hangers' AND kind='Weekly';
ALTER TABLE giveaway.claim ADD COLUMN hanger_color text
    CHECK (hanger_color IS NULL OR prize='Closet-Saver Hanger');
