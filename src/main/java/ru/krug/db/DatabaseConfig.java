package ru.krug.db;

import java.util.Map;

public record DatabaseConfig(String url, String user, String password, String migrationUser,
                             String migrationPassword, boolean demo) {
    public DatabaseConfig {
        if (!user.matches("[a-z_][a-z0-9_]{0,62}") || user.equals(migrationUser)) {
            throw new IllegalArgumentException("Укажите отдельную прикладную роль PostgreSQL в DB_USER.");
        }
    }

    public static DatabaseConfig from(Map<String, String> env) {
        return new DatabaseConfig(
                env.getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/krug"),
                env.getOrDefault("DB_USER", "krug_app"),
                required(env, "DB_PASSWORD"),
                env.getOrDefault("MIGRATION_DB_USER", "krug_migrator"),
                required(env, "MIGRATION_DB_PASSWORD"),
                Boolean.parseBoolean(env.get("DEMO_SEED")));
    }

    private static String required(Map<String, String> env, String name) {
        String value = env.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Задайте переменную окружения " + name);
        }
        return value;
    }

    @Override
    public String toString() {
        return "DatabaseConfig[demo=" + demo + "]";
    }
}
