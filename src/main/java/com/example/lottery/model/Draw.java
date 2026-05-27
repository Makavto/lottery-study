package com.example.lottery.model;

import java.time.LocalDateTime;
import java.util.List;

public class Draw {
    private int id;
    private String name;
    private DrawStatus status;
    private List<Integer> winningNumbers;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    public Draw() {
    }

    public Draw(
            int id,
            String name,
            DrawStatus status,
            List<Integer> winningNumbers,
            LocalDateTime createdAt,
            LocalDateTime completedAt
    ) {
        this.id = id;
        this.name = name;
        this.status = status;
        this.winningNumbers = winningNumbers;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public DrawStatus getStatus() {
        return status;
    }

    public List<Integer> getWinningNumbers() {
        return winningNumbers;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }
}
