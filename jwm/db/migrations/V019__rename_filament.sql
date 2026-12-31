ALTER TABLE giveaway.pla_inventory
    DROP CONSTRAINT pla_inventory_color_fkey,
    ADD FOREIGN KEY (color) REFERENCES giveaway.filament_color(name) ON UPDATE CASCADE;
ALTER TABLE giveaway.petg_inventory
    DROP CONSTRAINT petg_inventory_color_fkey,
    ADD FOREIGN KEY (color) REFERENCES giveaway.filament_color(name) ON UPDATE CASCADE;
ALTER TABLE giveaway.tpu_inventory
    DROP CONSTRAINT tpu_inventory_color_fkey,
    ADD FOREIGN KEY (color) REFERENCES giveaway.filament_color(name) ON UPDATE CASCADE;

DO $$
BEGIN
    EXECUTE format('GRANT UPDATE (name) ON giveaway.filament_color TO %I', current_database() || '_app');
END $$;
