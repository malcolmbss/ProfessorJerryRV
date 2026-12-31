ALTER TABLE giveaway.claim ADD COLUMN shelf_color text
    CHECK (shelf_color IS NULL OR prize='Shelf');
