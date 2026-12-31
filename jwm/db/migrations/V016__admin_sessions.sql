CREATE TABLE id_manager.admin_session (
    token_hash bytea PRIMARY KEY CHECK(octet_length(token_hash)=32),
    account_id bigint NOT NULL REFERENCES id_manager.account,
    expires_at timestamptz NOT NULL DEFAULT (now()+interval '15 minutes')
);
CREATE INDEX admin_session_expiry ON id_manager.admin_session(expires_at);
DO $$
BEGIN
    EXECUTE format('GRANT SELECT, DELETE, INSERT (token_hash,account_id)
        ON id_manager.admin_session TO %I',current_database() || '_app');
END $$;
