package com.example.lottery.controller;

import com.example.lottery.model.Draw;
import com.example.lottery.model.Ticket;
import com.example.lottery.service.LotteryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class LotteryController implements HttpHandler {
    private final LotteryService lotteryService;
    private final ObjectMapper objectMapper;

    public LotteryController() {
        this.lotteryService = new LotteryService();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.findAndRegisterModules();
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if (method.equals("POST") && path.equals("/draws")) {
                handleCreateDraw(exchange);
                return;
            }

            if (method.equals("GET") && path.equals("/draws")) {
                handleGetDraws(exchange);
                return;
            }

            if (method.equals("POST") && path.matches("^/draws/\\d+/tickets$")) {
                handleCreateTicket(exchange, path);
                return;
            }

            if (method.equals("POST") && path.matches("^/draws/\\d+/complete$")) {
                handleCompleteDraw(exchange, path);
                return;
            }

            if (method.equals("GET") && path.matches("^/tickets/\\d+$")) {
                handleGetTicket(exchange, path);
                return;
            }

            sendJson(exchange, 404, Map.of("error", "Endpoint not found"));
        } catch (ApiException e) {
            sendJson(exchange, e.getStatusCode(), Map.of("error", e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(exchange, 500, Map.of("error", "Internal server error"));
        }
    }

    private void handleCreateDraw(HttpExchange exchange) throws IOException {
        Map<String, Object> body = readBodyAsMap(exchange);

        String name = body.get("name") == null
                ? "Lottery draw"
                : body.get("name").toString();

        Draw draw = lotteryService.createDraw(name);

        sendJson(exchange, 201, draw);
    }

    private void handleGetDraws(HttpExchange exchange) throws IOException {
        List<Draw> draws = lotteryService.getActiveDraws();

        sendJson(exchange, 200, draws);
    }

    private void handleCreateTicket(HttpExchange exchange, String path) throws IOException {
        int drawId = extractId(path, 2);

        Map<String, Object> body = readBodyAsMap(exchange);

        String userName = body.get("userName") == null
                ? null
                : body.get("userName").toString();

        Object numbersObject = body.get("numbers");

        List<Integer> numbers = objectMapper.convertValue(
                numbersObject,
                new TypeReference<List<Integer>>() {
                }
        );

        Ticket ticket = lotteryService.createTicket(drawId, userName, numbers);

        sendJson(exchange, 201, ticket);
    }

    private void handleCompleteDraw(HttpExchange exchange, String path) throws IOException {
        int drawId = extractId(path, 2);

        Draw completedDraw = lotteryService.completeDraw(drawId);

        sendJson(exchange, 200, completedDraw);
    }

    private void handleGetTicket(HttpExchange exchange, String path) throws IOException {
        int ticketId = extractId(path, 2);

        Ticket ticket = lotteryService.getTicket(ticketId);

        sendJson(exchange, 200, ticket);
    }

    private Map<String, Object> readBodyAsMap(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();

        if (bytes.length == 0) {
            return Map.of();
        }

        return objectMapper.readValue(bytes, new TypeReference<Map<String, Object>>() {
        });
    }

    private int extractId(String path, int index) {
        String[] parts = path.split("/");
        return Integer.parseInt(parts[index]);
    }

    private void sendJson(HttpExchange exchange, int statusCode, Object response) throws IOException {
        byte[] responseBytes = objectMapper.writeValueAsBytes(response);

        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, responseBytes.length);

        try (var outputStream = exchange.getResponseBody()) {
            outputStream.write(responseBytes);
        }
    }
}
