CREATE TABLE cloudsense.accounts (
    username varchar(40) PRIMARY KEY,
    password_hash text NOT NULL,
    role text NOT NULL CHECK (role IN ('DEVELOPER', 'ADMIN')),
    created_at timestamptz NOT NULL DEFAULT now(),
    CHECK (username = lower(username)),
    CHECK ((username = 'admin') = (role = 'ADMIN'))
);
