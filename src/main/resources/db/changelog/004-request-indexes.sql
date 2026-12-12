CREATE UNIQUE INDEX uq_requests_current_pair
    ON friend_requests (LEAST(sender_id, recipient_id), GREATEST(sender_id, recipient_id))
    WHERE status = 'pending' OR friendship_active;

CREATE INDEX ix_requests_incoming ON friend_requests (recipient_id, id DESC) WHERE status = 'pending';
CREATE INDEX ix_requests_outgoing ON friend_requests (sender_id, id DESC);
CREATE INDEX ix_friends_by_sender ON friend_requests (sender_id, recipient_id) WHERE friendship_active;
CREATE INDEX ix_friends_by_recipient ON friend_requests (recipient_id, sender_id) WHERE friendship_active;
