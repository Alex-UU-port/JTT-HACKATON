package ru.krug;

import liquibase.exception.LiquibaseException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.krug.db.Database;

import java.sql.SQLException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MigrationTest {
    private static TestCluster pg;

    @BeforeAll
    static void start(@TempDir Path dir) throws Exception {
        pg = new TestCluster(dir);
        pg.createRoles();
    }

    @AfterAll
    static void stop() throws Exception {
        if (pg != null) {
            pg.close();
        }
    }

    @BeforeEach
    void emptySchema() throws Exception {
        pg.execute("DROP SCHEMA public CASCADE");
        pg.execute("CREATE SCHEMA public AUTHORIZATION krug_migrator");
        pg.execute("GRANT USAGE ON SCHEMA public TO krug_app");
    }

    @Test
    void schemaWithoutDemoAndRestrictedApplicationRole() throws Exception {
        try (var db = new Database(pg.config(false))) {
            assertEquals("5", pg.value("SELECT count(*) FROM databasechangelog"));
            assertEquals("0", pg.value("SELECT count(*) FROM users"));
            assertEquals("0", pg.value("SELECT count(*) FROM friend_requests"));
            for (String sql : new String[]{"DELETE FROM friend_requests", "UPDATE users SET invited_by_id = NULL",
                    "ALTER TABLE users DROP COLUMN login", "SELECT * FROM databasechangelog"}) {
                var error = assertThrows(SQLException.class, () -> db.transaction(connection -> {
                    try (var statement = connection.createStatement()) {
                        return statement.execute(sql);
                    }
                }));
                assertEquals("42501", error.getSQLState());
            }
        }
    }

    @Test
    void demoIsOptInAndRunsOnlyOnce() throws Exception {
        try (var ignored = new Database(pg.config(true))) {
            assertEquals("5", pg.value("SELECT count(*) FROM users WHERE invited_by_id IS NULL"));
            assertEquals("DEMO0001", pg.value("SELECT referral_code FROM users WHERE id = 1"));
            pg.execute("INSERT INTO users(login, referral_code) VALUES ('user6', 'DEMO0006')");
        }
        for (boolean demo : new boolean[]{true, false}) {
            try (var ignored = new Database(pg.config(demo))) {
                assertEquals("6", pg.value("SELECT count(*) FROM databasechangelog"));
                assertEquals("6", pg.value("SELECT id FROM users WHERE login = 'user6'"));
                assertEquals("6", pg.value("SELECT count(*) FROM users"));
            }
        }
    }

    @Test
    void cannotLoadDemoIntoNonEmptyDatabase() throws Exception {
        try (var ignored = new Database(pg.config(false))) {
            pg.execute("INSERT INTO users(login, referral_code) VALUES ('Mila', 'ABCDEFGH')");
        }
        assertThrows(LiquibaseException.class, () -> new Database(pg.config(true)));
        try (var ignored = new Database(pg.config(false))) {
            assertEquals("1", pg.value("SELECT count(*) FROM users"));
            assertEquals("Mila", pg.value("SELECT login FROM users"));
        }
    }

    @Test
    void checksumMismatchPreventsStartup() throws Exception {
        try (var ignored = new Database(pg.config(true))) {
            String checksum = pg.value("SELECT md5sum FROM databasechangelog WHERE id = '001-users'");
            pg.execute("UPDATE databasechangelog SET md5sum = '9:00000000000000000000000000000000' WHERE id = '001-users'");
            assertThrows(LiquibaseException.class, () -> new Database(pg.config(false)));
            pg.execute("UPDATE databasechangelog SET md5sum = '" + checksum + "' WHERE id = '001-users'");
        }
        try (var ignored = new Database(pg.config(true))) {
            assertEquals("5", pg.value("SELECT count(*) FROM users"));
        }
    }

    @Test
    void databaseRejectsInvalidStatesAndDuplicatePairs() throws Exception {
        try (var ignored = new Database(pg.config(true))) {
            String insert = "INSERT INTO friend_requests(sender_id, recipient_id) VALUES (2, 3)";
            pg.execute(insert);
            assertEquals("23514", assertThrows(SQLException.class,
                    () -> pg.execute("UPDATE friend_requests SET friendship_active = true")).getSQLState());
            pg.execute("UPDATE friend_requests SET status = 'accepted', closed_at = clock_timestamp(), friendship_active = true");
            String reverse = "INSERT INTO friend_requests(sender_id, recipient_id) VALUES (3, 2)";
            assertEquals("23505", assertThrows(SQLException.class, () -> pg.execute(reverse)).getSQLState());
            assertEquals("23505", assertThrows(SQLException.class, () -> pg.execute("""
                    INSERT INTO friend_requests(sender_id, recipient_id, status, closed_at, friendship_active)
                    VALUES (2, 3, 'accepted', clock_timestamp(), true)
                    """)).getSQLState());
            pg.execute("UPDATE friend_requests SET friendship_active = false");
            pg.execute(reverse);
            assertEquals("2", pg.value("SELECT count(*) FROM friend_requests"));
        }
    }
}
