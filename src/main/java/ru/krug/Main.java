package ru.krug;

import ru.krug.db.Database;
import ru.krug.db.DatabaseConfig;
import ru.krug.http.Api;
import ru.krug.users.ReferralCodes;
import ru.krug.users.UserService;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        var env = System.getenv();
        int port = Integer.parseInt(env.getOrDefault("HTTP_PORT", "8080"));
        String host = env.getOrDefault("HTTP_HOST", "127.0.0.1");
        var database = new Database(DatabaseConfig.from(env));
        try {
            var app = new Api(new UserService(database, new ReferralCodes())).server().start(host, port);
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    app.stop();
                } finally {
                    database.close();
                }
            }));
        } catch (RuntimeException e) {
            database.close();
            throw e;
        }
    }
}
