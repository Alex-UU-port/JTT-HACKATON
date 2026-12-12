CREATE UNIQUE INDEX uq_users_login_ci ON users (lower(login COLLATE "C"));
CREATE UNIQUE INDEX uq_users_referral_code ON users (referral_code);
CREATE INDEX ix_users_inviter ON users (invited_by_id, id);
