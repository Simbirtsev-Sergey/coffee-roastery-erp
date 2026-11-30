CREATE TABLE IF NOT EXISTS users (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login                VARCHAR(50)  NOT NULL UNIQUE,
    full_name            VARCHAR(150) NOT NULL,
    email                VARCHAR(150) NOT NULL UNIQUE,
    password_hash        VARCHAR(100) NOT NULL,
    must_change_password BOOLEAN      NOT NULL DEFAULT TRUE,
    role                 VARCHAR(30)  NOT NULL,
    enabled              BOOLEAN NOT  NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT users_role_check CHECK (role IN (
        'ADMIN', 'MANAGER', 'PROCUREMENT_MANAGER', 'SALES_MANAGER',
        'STOREKEEPER', 'TECHNOLOGIST', 'ACCOUNTANT'
    ))
);

CREATE TABLE IF NOT EXISTS refresh_sessions (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,

    CONSTRAINT refresh_sessions_expiry_check
    CHECK (expires_at > created_at)
    );

CREATE INDEX IF NOT EXISTS refresh_sessions_user_id_idx
    ON refresh_sessions (user_id);