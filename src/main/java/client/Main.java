package client;

import com.beust.jcommander.ParameterException;
import network.SocketConnection;

import java.io.IOException;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public class Main {

    private static final String HOST = "localhost";
    private static final int PORT = 8080;

    public static void main(String[] args) {

        try {
            CommandLineArguments cla = CommandLineArguments.parse(args);
            String jsonPayload = RequestJsonBuilder.from(cla);

            try (SocketConnection client = new SocketConnection(new Socket(HOST, PORT))) {
                System.out.println("Client started!");

                client.write(jsonPayload);

                String jsonResponse = client.read();

                System.out.println("Sent: " + jsonPayload);
                System.out.println("Received: " + jsonResponse);
            }

        } catch (ParameterException | InvalidArgumentException e) {
            System.err.println("Invalid arguments: " + e.getMessage());

        } catch (IOException e) {
            System.err.println("Connection error: " + e.getMessage());
        }
    }
}
