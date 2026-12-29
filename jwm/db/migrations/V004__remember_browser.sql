CREATE TABLE id_manager.remember_browser (
    token_hash bytea PRIMARY KEY CHECK (octet_length(token_hash) = 32),
    account_id bigint NOT NULL REFERENCES id_manager.account(account_id) ON DELETE CASCADE,
    expires_at timestamptz NOT NULL
);
CREATE INDEX remember_browser_expiry ON id_manager.remember_browser(expires_at);
CREATE INDEX remember_browser_account ON id_manager.remember_browser(account_id);

DO $$
BEGIN
    EXECUTE format('GRANT SELECT, INSERT, UPDATE (expires_at), DELETE
        ON id_manager.remember_browser TO %I', current_database() || '_app');
END $$;
