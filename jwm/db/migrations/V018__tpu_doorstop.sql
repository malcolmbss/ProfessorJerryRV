CREATE TABLE giveaway.tpu_inventory (
    color text PRIMARY KEY REFERENCES giveaway.filament_color,
    available boolean NOT NULL DEFAULT true,
    carried boolean NOT NULL DEFAULT true,
    CHECK(carried OR NOT available)
);
INSERT INTO giveaway.filament_color(name,hex,position) VALUES ('Black','#24262a',12)
    ON CONFLICT (lower(name)) DO NOTHING;
INSERT INTO giveaway.tpu_inventory(color) SELECT name FROM giveaway.filament_color WHERE lower(name)='black';
INSERT INTO giveaway.prize(name,kind) VALUES ('Flexible RV Doorstop','Weekly');
ALTER TABLE giveaway.claim ADD COLUMN doorstop_color text
    CHECK (doorstop_color IS NULL OR prize='Flexible RV Doorstop');
DO $$
BEGIN
    EXECUTE format('GRANT SELECT, INSERT, DELETE, UPDATE (available, carried)
        ON giveaway.tpu_inventory TO %I',current_database() || '_app');
END $$;
