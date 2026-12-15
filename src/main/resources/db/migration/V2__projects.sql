CREATE TABLE cloudsense.projects (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    owner varchar(40) NOT NULL REFERENCES cloudsense.accounts(username),
    name varchar(63) NOT NULL,
    repository varchar(140) NOT NULL,
    branch varchar(128) NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (owner, name)
);
