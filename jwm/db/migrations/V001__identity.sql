-- Run once per application database as its migration owner.
-- The runtime login gets explicit grants separately.
CREATE SCHEMA id_manager;

CREATE TABLE id_manager.account (
    account_id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    email_verified_at timestamptz,
    disabled_at timestamptz,
    CONSTRAINT account_email_format CHECK (
        email ~ '^[^@[:space:]]+@[^@[:space:]]+$'
    )
);

-- Preserve spelling for delivery. Use lower(email) for sign-in lookups.
CREATE UNIQUE INDEX account_email_unique ON id_manager.account (lower(email));
