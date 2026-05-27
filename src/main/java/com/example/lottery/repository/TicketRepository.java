package com.example.lottery.repository;

import com.example.lottery.config.Database;
import com.example.lottery.model.Ticket;
import com.example.lottery.model.TicketStatus;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class TicketRepository {

    public Ticket create(int drawId, String userName, List<Integer> numbers) {
        String sql = """
                INSERT INTO tickets (draw_id, user_name, numbers, status)
                VALUES (?, ?, ?, ?)
                RETURNING id, draw_id, user_name, numbers, status, created_at
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            Array array = connection.createArrayOf("INTEGER", numbers.toArray(new Integer[0]));

            statement.setInt(1, drawId);
            statement.setString(2, userName);
            statement.setArray(3, array);
            statement.setString(4, TicketStatus.PENDING.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapTicket(resultSet);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to create ticket", e);
        }

        throw new RuntimeException("Failed to create ticket");
    }

    public Optional<Ticket> findById(int id) {
        String sql = """
                SELECT id, draw_id, user_name, numbers, status, created_at
                FROM tickets
                WHERE id = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapTicket(resultSet));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find ticket", e);
        }

        return Optional.empty();
    }

    public List<Ticket> findByDrawId(Connection connection, int drawId) throws SQLException {
        String sql = """
                SELECT id, draw_id, user_name, numbers, status, created_at
                FROM tickets
                WHERE draw_id = ?
                ORDER BY id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, drawId);

            try (ResultSet resultSet = statement.executeQuery()) {
                List<Ticket> tickets = new java.util.ArrayList<>();

                while (resultSet.next()) {
                    tickets.add(mapTicket(resultSet));
                }

                return tickets;
            }
        }
    }

    public void updateStatus(Connection connection, int ticketId, TicketStatus status) throws SQLException {
        String sql = """
                UPDATE tickets
                SET status = ?
                WHERE id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, ticketId);
            statement.executeUpdate();
        }
    }

    private Ticket mapTicket(ResultSet resultSet) throws SQLException {
        return new Ticket(
                resultSet.getInt("id"),
                resultSet.getInt("draw_id"),
                resultSet.getString("user_name"),
                readIntegerArray(resultSet.getArray("numbers")),
                TicketStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("created_at").toLocalDateTime()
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
