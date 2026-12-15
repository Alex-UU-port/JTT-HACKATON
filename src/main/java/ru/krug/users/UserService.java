package ru.krug.users;

import org.postgresql.util.PSQLException;
import ru.krug.db.Database;
import ru.krug.db.Sql;

import java.sql.SQLException;
import java.util.List;
import java.util.function.Supplier;

import static ru.krug.Problem.*;

public final class UserService {
    private static final int MAX_ATTEMPTS = 5;
    private final Database database;
    private final Supplier<String> codes;

    public UserService(Database database, Supplier<String> codes) {
        this.database = database;
        this.codes = codes;
    }

    public Profile register(String login, String referralCode) throws SQLException {
        if (login == null || !login.matches("[A-Za-z0-9_]{1,32}")) {
            throw INVALID_LOGIN.error();
        }
        if (referralCode != null && !referralCode.matches("[A-Z0-9]{8}")) {
            throw INVALID_REFERRAL_CODE.error();
        }
        try {
            return database.transaction(connection -> {
                var users = new UserRepository(new Sql(connection));
                if (users.loginTaken(login)) {
                    throw LOGIN_TAKEN.error();
                }
                Integer inviter = referralCode == null ? null :
                        users.inviter(referralCode).orElseThrow(UNKNOWN_REFERRAL_CODE::error);
                for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                    var id = users.insert(login, codes.get(), inviter);
                    if (id.isPresent()) {
                        return users.profile(id.get()).orElseThrow();
                    }
                }
                throw SERVICE_UNAVAILABLE.error();
            });
        } catch (PSQLException e) {
            if ("23505".equals(e.getSQLState()) && e.getServerErrorMessage() != null
                    && "uq_users_login_ci".equals(e.getServerErrorMessage().getConstraint())) {
                throw LOGIN_TAKEN.error();
            }
            throw e;
        }
    }

    public Profile profile(int id) throws SQLException {
        return database.transaction(connection -> new UserRepository(new Sql(connection))
                .profile(id).orElseThrow(UNAUTHENTICATED::error));
    }

    public List<UserSummary> referrals(int id) throws SQLException {
        return database.transaction(connection -> new UserRepository(new Sql(connection)).referrals(id));
    }
}
