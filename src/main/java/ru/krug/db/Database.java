package ru.krug.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.jvm.JdbcConnection;
import liquibase.exception.LiquibaseException;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class Database implements AutoCloseable {
    private static final Logger LOG = LoggerFactory.getLogger(Database.class);
    private final HikariDataSource pool;

    public Database(DatabaseConfig config) throws SQLException, LiquibaseException {
        migrate(config);
        HikariConfig hikari = new HikariConfig();
        hikari.setJdbcUrl(config.url());
        hikari.setUsername(config.user());
        hikari.setPassword(config.password());
        hikari.setTransactionIsolation("TRANSACTION_READ_COMMITTED");
        hikari.setConnectionTimeout(3000);
        hikari.setMinimumIdle(1);
        hikari.setMaximumPoolSize(10);
        pool = new HikariDataSource(hikari);
        try (var connection = pool.getConnection(); var query = connection.createStatement()) {
            query.execute("SELECT u.id, r.id FROM users u, friend_requests r LIMIT 0");
        } catch (SQLException e) {
            pool.close();
            throw e;
        }
    }

    private static void migrate(DatabaseConfig config) throws SQLException, LiquibaseException {
        try (var connection = DriverManager.getConnection(config.url(), config.migrationUser(), config.migrationPassword());
             var liquibase = new Liquibase("db/changelog/master.yaml",
                     new ClassLoaderResourceAccessor(), new JdbcConnection(connection))) {
            liquibase.setChangeLogParameter("appRole", config.user());
            liquibase.validate();
            liquibase.update(new Contexts(config.demo() ? "demo" : "normal"), new LabelExpression());
        }
    }

    public <T> T transaction(Work<T> work) throws SQLException {
        try (var connection = pool.getConnection()) {
            connection.setAutoCommit(false);
            try {
                T result = work.execute(connection);
                connection.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                    LOG.debug("Транзакция отменена");
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                    LOG.warn("Не удалось подтвердить откат транзакции");
                }
                throw e;
            }
        }
    }

    @Override
    public void close() {
        pool.close();
    }

    @FunctionalInterface
    public interface Work<T> {
        T execute(Connection connection) throws SQLException;
    }
}
