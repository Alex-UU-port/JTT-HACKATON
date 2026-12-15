package ru.krug.users;

import ru.krug.db.Sql;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

record UserRepository(Sql sql) {
    boolean loginTaken(String login) throws SQLException {
        return sql.one("""
                SELECT 1 FROM users WHERE lower(login COLLATE "C") = ?
                """, row -> true, login.toLowerCase(Locale.ROOT)).isPresent();
    }

    Optional<Integer> inviter(String code) throws SQLException {
        return sql.one("SELECT id FROM users WHERE referral_code = ?", row -> row.getInt(1), code);
    }

    Optional<Integer> insert(String login, String code, Integer inviter) throws SQLException {
        return sql.one("""
                INSERT INTO users (login, referral_code, invited_by_id) VALUES (?, ?, ?)
                ON CONFLICT (referral_code) DO NOTHING
                RETURNING id
                """, row -> row.getInt("id"), login, code, inviter);
    }

    Optional<Profile> profile(int id) throws SQLException {
        return sql.one("""
                SELECT u.id, u.login, u.referral_code, u.invited_by_id, i.login AS invited_by_login
                FROM users u LEFT JOIN users i ON i.id = u.invited_by_id
                WHERE u.id = ?
                """, row -> new Profile(row.getInt("id"), row.getString("login"),
                row.getString("referral_code"), row.getObject("invited_by_id", Integer.class),
                row.getString("invited_by_login")), id);
    }

    List<UserSummary> referrals(int id) throws SQLException {
        return sql.list("SELECT id, login FROM users WHERE invited_by_id = ? ORDER BY id",
                row -> new UserSummary(row.getInt("id"), row.getString("login")), id);
    }
}
