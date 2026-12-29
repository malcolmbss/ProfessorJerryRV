REVOKE CREATE ON SCHEMA public FROM PUBLIC;
DO $$
DECLARE
    app_role text := current_database() || '_app';
BEGIN
    EXECUTE format('GRANT USAGE ON SCHEMA id_manager TO %I', app_role);
    EXECUTE format('GRANT SELECT, INSERT (email), UPDATE (email_verified_at)
                    ON id_manager.account TO %I', app_role);
END $$;
