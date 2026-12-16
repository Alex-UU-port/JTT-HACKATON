package ru.krug.friends;

import ru.krug.db.Database;
import ru.krug.db.Sql;

import java.sql.SQLException;
import java.util.List;

import static ru.krug.Problem.*;

public final class FriendService {
    private final Database database;

    public FriendService(Database database) {
        this.database = database;
    }

    public FriendRequest send(int sender, int recipient) throws SQLException {
        if (sender == recipient) {
            throw SELF_REQUEST.error();
        }
        return database.transaction(connection -> {
            var requests = new FriendRepository(new Sql(connection));
            requests.lockPair(sender, recipient);
            var current = requests.current(sender, recipient);
            if (current.isEmpty()) {
                var id = requests.insert(sender, recipient);
                if (id.isPresent()) {
                    return requests.find(id.get()).orElseThrow();
                }
                current = requests.current(sender, recipient);
            }
            var request = current.orElseThrow();
            if (request.friendshipActive()) {
                throw ALREADY_FRIENDS.error();
            }
            if (request.senderId() != sender) {
                throw INCOMING_PENDING.error();
            }
            return request;
        });
    }

    public List<FriendRequest> incoming(int recipient) throws SQLException {
        return database.transaction(connection -> new FriendRepository(new Sql(connection)).incoming(recipient));
    }
}
