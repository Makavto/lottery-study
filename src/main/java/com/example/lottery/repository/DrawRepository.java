package com.example.lottery.repository;

import com.example.lottery.config.Database;
import com.example.lottery.model.Draw;
import com.example.lottery.model.DrawStatus;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class DrawRepository {

    public Draw create(String name) {
        String sql = """
                INSERT INTO draws (name, status)
                VALUES (?, ?)
                RETURNING id, name, status, winning_numbers, created_at, completed_at
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, DrawStatus.ACTIVE.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapDraw(resultSet);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create draw", e);
        }

        throw new RuntimeException("Failed to create draw");
    }

    public List<Draw> findActive() {
        String sql = """
                SELECT id, name, status, winning_numbers, created_at, completed_at
                FROM draws
                WHERE status = ?
                ORDER BY id
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, DrawStatus.ACTIVE.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                List<Draw> draws = new java.util.ArrayList<>();

                while (resultSet.next()) {
                    draws.add(mapDraw(resultSet));
                }

                return draws;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to load active draws", e);
        }
    }

    public Optional<Draw> findById(int id) {
        String sql = """
                SELECT id, name, status, winning_numbers, created_at, completed_at
                FROM draws
                WHERE id = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapDraw(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find draw", e);
        }

        return Optional.empty();
    }

    public Optional<Draw> findByIdForUpdate(Connection connection, int id) throws SQLException {
        String sql = """
                SELECT id, name, status, winning_numbers, created_at, completed_at
                FROM draws
                WHERE id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapDraw(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    public Draw complete(Connection connection, int id, List<Integer> winningNumbers) throws SQLException {
        String sql = """
                UPDATE draws
                SET status = ?, winning_numbers = ?, completed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                RETURNING id, name, status, winning_numbers, created_at, completed_at
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Array array = connection.createArrayOf("INTEGER", winningNumbers.toArray(new Integer[0]));

            statement.setString(1, DrawStatus.COMPLETED.name());
            statement.setArray(2, array);
            statement.setInt(3, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapDraw(resultSet);
                }
            }
        }

        throw new RuntimeException("Failed to complete draw");
    }

    private Draw mapDraw(ResultSet resultSet) throws SQLException {
        return new Draw(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                DrawStatus.valueOf(resultSet.getString("status")),
                readIntegerArray(resultSet.getArray("winning_numbers")),
                resultSet.getTimestamp("created_at").toLocalDateTime(),
                resultSet.getTimestamp("completed_at") == null
                        ? null
                        : resultSet.getTimestamp("completed_at").toLocalDateTime()
        );
    }

    private List<Integer> readIntegerArray(Array array) throws SQLException {
        if (array == null) {
            return null;
        }

        Integer[] values = (Integer[]) array.getArray();

        if (values == null) {
            return Collections.emptyList();
        }

        return Arrays.asList(values);
    }
}
