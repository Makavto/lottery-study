package com.example.lottery;

import com.example.lottery.config.Database;
import com.example.lottery.controller.LotteryController;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class App {
    public static void main(String[] args) throws Exception {
        Database.initSchema();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));

        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", new LotteryController());
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("Lottery API started on port " + port);
    }
}
