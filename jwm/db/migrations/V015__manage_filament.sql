CREATE UNIQUE INDEX filament_color_name_ci ON giveaway.filament_color(lower(name));
ALTER TABLE giveaway.filament_color ADD COLUMN revision bigint NOT NULL DEFAULT 0;
ALTER TABLE giveaway.pla_inventory ADD COLUMN carried boolean NOT NULL DEFAULT true;
ALTER TABLE giveaway.petg_inventory ADD COLUMN carried boolean NOT NULL DEFAULT true;
ALTER TABLE giveaway.pla_inventory ADD CHECK (carried OR NOT available);
ALTER TABLE giveaway.petg_inventory ADD CHECK (carried OR NOT available);

DO $$
DECLARE app_role text := current_database() || '_app';
BEGIN
    EXECUTE format('GRANT SELECT, INSERT (name, hex), UPDATE (hex, revision)
        ON giveaway.filament_color TO %I', app_role);
    EXECUTE format('GRANT SELECT, INSERT, UPDATE (available, carried)
        ON giveaway.pla_inventory, giveaway.petg_inventory TO %I', app_role);
END $$;
