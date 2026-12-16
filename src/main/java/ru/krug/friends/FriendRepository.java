package ru.krug.friends;

import ru.krug.db.Sql;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import static ru.krug.Problem.USER_NOT_FOUND;

record FriendRepository(Sql sql) {
    private static final String REQUEST = """
            SELECT r.id, r.sender_id, s.login AS sender_login, r.recipient_id, t.login AS recipient_login,
                   r.status, r.friendship_active
            FROM friend_requests r
            JOIN users s ON s.id = r.sender_id
            JOIN users t ON t.id = r.recipient_id
            """;

    void lockPair(int first, int second) throws SQLException {
        int locked = sql.one("SELECT count(*) FROM public.lock_participants(?, ?)",
                row -> row.getInt(1), first, second).orElseThrow();
        if (locked != 2) {
            throw USER_NOT_FOUND.error();
        }
    }

    Optional<FriendRequest> current(int first, int second) throws SQLException {
        return sql.one(REQUEST + """
                WHERE (r.status = 'pending' OR r.friendship_active)
                  AND LEAST(r.sender_id, r.recipient_id) = ?
                  AND GREATEST(r.sender_id, r.recipient_id) = ?
                """, FriendRepository::map, Math.min(first, second), Math.max(first, second));
    }

    Optional<Integer> insert(int sender, int recipient) throws SQLException {
        return sql.one("""
                INSERT INTO friend_requests (sender_id, recipient_id) VALUES (?, ?)
                ON CONFLICT DO NOTHING RETURNING id
                """, row -> row.getInt(1), sender, recipient);
    }

    Optional<FriendRequest> find(int id) throws SQLException {
        return sql.one(REQUEST + "WHERE r.id = ?", FriendRepository::map, id);
    }

    List<FriendRequest> incoming(int recipient) throws SQLException {
        return sql.list(REQUEST + """
                WHERE r.recipient_id = ? AND r.status = 'pending' ORDER BY r.id DESC
                """, FriendRepository::map, recipient);
    }

    private static FriendRequest map(ResultSet row) throws SQLException {
        return new FriendRequest(row.getInt("id"), row.getInt("sender_id"), row.getString("sender_login"),
                row.getInt("recipient_id"), row.getString("recipient_login"),
                FriendRequest.Status.valueOf(row.getString("status").toUpperCase(Locale.ROOT)),
                row.getBoolean("friendship_active"));
    }
}
