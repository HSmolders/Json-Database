package server;

import server.database.Database;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.SocketException;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class Main {

    private static final int PORT = 8080;

    public static void main(String[] args) {

        Database database;
        try {
            database = new Database(Path.of("data", "db.json"));
        } catch (UncheckedIOException e) {
            System.err.println("Failed to load database: " + e.getMessage() );
            return;
        }

        RequestHandler requestHandler = new RequestHandler(database);
        ExecutorService executor = Executors.newFixedThreadPool(4);

        try (ServerSocket server = new ServerSocket(PORT)) {
            System.out.println("Server Started!");

            Runnable onExit = () -> {
                try {
                    server.close();
                } catch (IOException e) {
                    System.err.println(e.getMessage());
                }
            };

            try {
                while (!server.isClosed()) {
                    executor.execute(new ClientHandler(server.accept(), requestHandler, onExit));
                }
            } catch (SocketException e) {
                if (!server.isClosed()) {
                    throw e;
                }
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
        finally {
            executor.shutdown();
        }
    }
}
