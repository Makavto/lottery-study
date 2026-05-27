package com.example.lottery.model;

import java.time.LocalDateTime;
import java.util.List;

public class Ticket {
    private int id;
    private int drawId;
    private String userName;
    private List<Integer> numbers;
    private TicketStatus status;
    private LocalDateTime createdAt;

    public Ticket() {
    }

    public Ticket(
            int id,
            int drawId,
            String userName,
            List<Integer> numbers,
            TicketStatus status,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.drawId = drawId;
        this.userName = userName;
        this.numbers = numbers;
        this.status = status;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getDrawId() {
        return drawId;
    }

    public String getUserName() {
        return userName;
    }

    public List<Integer> getNumbers() {
        return numbers;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
