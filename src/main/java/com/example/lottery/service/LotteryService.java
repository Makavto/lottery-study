package com.example.lottery.service;

import com.example.lottery.config.Database;
import com.example.lottery.controller.ApiException;
import com.example.lottery.model.Draw;
import com.example.lottery.model.DrawStatus;
import com.example.lottery.model.Ticket;
import com.example.lottery.model.TicketStatus;
import com.example.lottery.repository.DrawRepository;
import com.example.lottery.repository.TicketRepository;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class LotteryService {
    private static final int NUMBERS_COUNT = 6;
    private static final int MIN_NUMBER = 1;
    private static final int MAX_NUMBER = 49;

    private final DrawRepository drawRepository;
    private final TicketRepository ticketRepository;
    private final Random random;

    public LotteryService() {
        this.drawRepository = new DrawRepository();
        this.ticketRepository = new TicketRepository();
        this.random = new Random();
    }

    public Draw createDraw(String name) {
        if (name == null || name.isBlank()) {
            name = "Lottery draw";
        }

        return drawRepository.create(name.trim());
    }

    public List<Draw> getActiveDraws() {
        return drawRepository.findActive();
    }

    public Ticket createTicket(int drawId, String userName, List<Integer> numbers) {
        if (userName == null || userName.isBlank()) {
            throw new ApiException(400, "userName is required");
        }

        validateNumbers(numbers);

        Draw draw = drawRepository.findById(drawId)
                .orElseThrow(() -> new ApiException(404, "Draw not found"));

        if (draw.getStatus() != DrawStatus.ACTIVE) {
            throw new ApiException(400, "Cannot buy ticket for completed draw");
        }

        return ticketRepository.create(drawId, userName.trim(), numbers);
    }

    public Draw completeDraw(int drawId) {
        try (Connection connection = Database.getConnection()) {
            connection.setAutoCommit(false);

            try {
                Draw draw = drawRepository.findByIdForUpdate(connection, drawId)
                        .orElseThrow(() -> new ApiException(404, "Draw not found"));

                if (draw.getStatus() == DrawStatus.COMPLETED) {
                    throw new ApiException(400, "Draw is already completed");
                }

                List<Integer> winningNumbers = generateWinningNumbers();

                Draw completedDraw = drawRepository.complete(connection, drawId, winningNumbers);

                List<Ticket> tickets = ticketRepository.findByDrawId(connection, drawId);

                for (Ticket ticket : tickets) {
                    TicketStatus resultStatus = isWinningTicket(ticket.getNumbers(), winningNumbers)
                            ? TicketStatus.WIN
                            : TicketStatus.LOSE;

                    ticketRepository.updateStatus(connection, ticket.getId(), resultStatus);
                }

                connection.commit();

                return completedDraw;
            } catch (RuntimeException | SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to complete draw", e);
        }
    }

    public Ticket getTicket(int ticketId) {
        return ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ApiException(404, "Ticket not found"));
    }

    private void validateNumbers(List<Integer> numbers) {
        if (numbers == null) {
            throw new ApiException(400, "numbers is required");
        }

        if (numbers.size() != NUMBERS_COUNT) {
            throw new ApiException(400, "Ticket must contain exactly 6 numbers");
        }

        Set<Integer> uniqueNumbers = new HashSet<>();

        for (Integer number : numbers) {
            if (number == null) {
                throw new ApiException(400, "numbers cannot contain null values");
            }

            if (number < MIN_NUMBER || number > MAX_NUMBER) {
                throw new ApiException(400, "Each number must be between 1 and 49");
            }

            if (!uniqueNumbers.add(number)) {
                throw new ApiException(400, "Ticket numbers must be unique");
            }
        }
    }

    private List<Integer> generateWinningNumbers() {
        Set<Integer> result = new HashSet<>();

        while (result.size() < NUMBERS_COUNT) {
            int number = random.nextInt(MAX_NUMBER - MIN_NUMBER + 1) + MIN_NUMBER;
            result.add(number);
        }

        return new ArrayList<>(result)
                .stream()
                .sorted()
                .toList();
    }

    private boolean isWinningTicket(List<Integer> ticketNumbers, List<Integer> winningNumbers) {
        return new HashSet<>(ticketNumbers).equals(new HashSet<>(winningNumbers));
    }
}
