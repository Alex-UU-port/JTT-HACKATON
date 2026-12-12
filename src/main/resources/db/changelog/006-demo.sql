INSERT INTO users (id, login, referral_code) OVERRIDING SYSTEM VALUE VALUES
    (1, 'user1', 'DEMO0001'),
    (2, 'user2', 'DEMO0002'),
    (3, 'user3', 'DEMO0003'),
    (4, 'user4', 'DEMO0004'),
    (5, 'user5', 'DEMO0005');

ALTER TABLE users ALTER COLUMN id RESTART WITH 6;
