CREATE TABLE giveaway.filament_color (
    name text PRIMARY KEY, hex text NOT NULL CHECK(hex ~ '^#[0-9a-fA-F]{6}$'),
    position integer NOT NULL DEFAULT 100
);
INSERT INTO giveaway.filament_color VALUES
    ('Light blue','#bad5ef',0),
    ('Blue','#2563ce',1),
    ('Navy blue','#182e56',2),
    ('Teal','#008685',3),
    ('Green','#209648',4),
    ('Yellow','#ffda24',5),
    ('Gold','#d59c23',6),
    ('Orange','#fa7819',7),
    ('Red','#cf252c',8),
    ('Pink','#f79cbc',9),
    ('Purple','#8144aa',10),
    ('Brown','#804827',11),
    ('Black','#24262a',12),
    ('Gray','#82858b',13),
    ('Silver','#bec1c7',14),
    ('White','#ffffff',15);

CREATE TABLE giveaway.petg_inventory (
    color text PRIMARY KEY REFERENCES giveaway.filament_color, available boolean NOT NULL DEFAULT true
);
CREATE TABLE giveaway.pla_inventory (
    color text PRIMARY KEY REFERENCES giveaway.filament_color, available boolean NOT NULL DEFAULT true
);
INSERT INTO giveaway.petg_inventory(color) SELECT name FROM giveaway.filament_color WHERE name <> 'Pink';
INSERT INTO giveaway.pla_inventory(color) VALUES ('Pink');

CREATE VIEW giveaway.accessory_colors AS
SELECT c.name,c.hex,c.position,p.available IS TRUE AS hanger
FROM giveaway.filament_color c
LEFT JOIN giveaway.petg_inventory p ON p.color=c.name
LEFT JOIN giveaway.pla_inventory a ON a.color=c.name
WHERE p.available OR a.available;

ALTER TABLE giveaway.claim ADD COLUMN bin_color text
    CHECK (bin_color IS NULL OR prize='Cabinet handle trash bin');
DO $$
BEGIN
    EXECUTE format('GRANT SELECT ON giveaway.accessory_colors TO %I', current_database() || '_app');
END $$;
