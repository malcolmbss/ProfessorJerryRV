-- Claims retain their original color names independently of the catalog.
DO $$
BEGIN
    EXECUTE format('GRANT DELETE ON giveaway.pla_inventory, giveaway.petg_inventory,
        giveaway.filament_color TO %I',current_database() || '_app');
END $$;
