CREATE TABLE users (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY CHECK (id > 0),
    login varchar(32) COLLATE "C" NOT NULL CHECK (login ~ '^[A-Za-z0-9_]{1,32}$'),
    referral_code varchar(8) COLLATE "C" NOT NULL CHECK (referral_code ~ '^[A-Z0-9]{8}$'),
    invited_by_id integer REFERENCES users(id) CHECK (invited_by_id <> id),
    created_at timestamptz NOT NULL DEFAULT clock_timestamp()
);
