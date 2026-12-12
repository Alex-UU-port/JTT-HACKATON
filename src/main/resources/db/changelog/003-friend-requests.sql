CREATE TABLE friend_requests (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY CHECK (id > 0),
    sender_id integer NOT NULL REFERENCES users(id),
    recipient_id integer NOT NULL REFERENCES users(id),
    status varchar(9) NOT NULL DEFAULT 'pending',
    friendship_active boolean NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL DEFAULT clock_timestamp(),
    closed_at timestamptz,
    CHECK (sender_id <> recipient_id),
    CHECK (status IN ('pending', 'accepted', 'rejected', 'cancelled')),
    CHECK (NOT friendship_active OR status = 'accepted'),
    CHECK ((status = 'pending') = (closed_at IS NULL)),
    CHECK (closed_at >= created_at)
);
