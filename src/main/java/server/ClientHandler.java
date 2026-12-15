package server;

import com.google.gson.Gson;
import network.SocketConnection;
import protocol.InvalidPayloadException;
import protocol.RequestPayload;
import protocol.RequestPayloadParser;
import protocol.RequestResponse;
import server.request.ExitRequest;
import server.request.Request;
import server.request.RequestCommandFactory;

import java.io.IOException;
import java.net.Socket;

public class ClientHandler implements Runnable {

    private static final Gson GSON = new Gson();

    private final Socket socket;
    private final RequestHandler requestHandler;
    private final Runnable onExit;

    public ClientHandler(Socket socket, RequestHandler requestHandler,  Runnable onExit) {
        this.socket = socket;
        this.requestHandler = requestHandler;
        this.onExit = onExit;
    }

    @Override
    public void run() {
        try (SocketConnection connection = new SocketConnection(socket)) {

            try {
                String jsonPayload = connection.read();

                RequestPayload payload = RequestPayloadParser.from(jsonPayload);
                Request request = RequestCommandFactory.from(payload);

                RequestResponse response = requestHandler.handle(request);

                connection.write(GSON.toJson(response));

                if (request instanceof ExitRequest) {
                    onExit.run();
                }

            } catch (InvalidPayloadException e) {
                connection.write(GSON.toJson(
                        RequestResponse.error(e.getMessage())));
            }

        } catch (IOException e) {
            System.err.println("Client connection error: " + e.getMessage());
        }
    }
}
