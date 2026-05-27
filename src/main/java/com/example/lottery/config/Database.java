package com.example.lottery.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {
    private static final String DEFAULT_URL = "jdbc:postgresql://localhost:5432/lottery";
    private static final String DEFAULT_USER = "lottery";
    private static final String DEFAULT_PASSWORD = "lottery";

    public static Connection getConnection() throws SQLException {
        String url = System.getenv().getOrDefault("DB_URL", DEFAULT_URL);
        String user = System.getenv().getOrDefault("DB_USER", DEFAULT_USER);
        String password = System.getenv().getOrDefault("DB_PASSWORD", DEFAULT_PASSWORD);

        return DriverManager.getConnection(url, user, password);
    }

    public static void initSchema() {
        String createDrawsTable = """
                CREATE TABLE IF NOT EXISTS draws (
                    id SERIAL PRIMARY KEY,
                    name VARCHAR(255) NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    winning_numbers INTEGER[],
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    completed_at TIMESTAMP
                );
                """;

        String createTicketsTable = """
                CREATE TABLE IF NOT EXISTS tickets (
                    id SERIAL PRIMARY KEY,
                    draw_id INTEGER NOT NULL REFERENCES draws(id) ON DELETE CASCADE,
                    user_name VARCHAR(255) NOT NULL,
                    numbers INTEGER[] NOT NULL,
                    status VARCHAR(20) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                );
                """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(createDrawsTable);
            statement.execute(createTicketsTable);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize database schema", e);
        }
    }
}
