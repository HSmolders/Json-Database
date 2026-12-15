package network;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class SocketConnection implements AutoCloseable {

    private final Socket socket;
    private final DataInputStream input;
    private final DataOutputStream output;

    private static final int MAX_MESSAGE_SIZE = 1024 * 1024;

    public SocketConnection(Socket socket) throws IOException {
        this.socket = socket;

        this.input = new DataInputStream(
                new BufferedInputStream(socket.getInputStream()));

        this.output = new DataOutputStream(
                new BufferedOutputStream(socket.getOutputStream()));
    }

    public void write(String s) throws IOException {

        byte[] bytes = s.getBytes(StandardCharsets.UTF_8);

        validateLength(bytes.length);

        output.writeInt(bytes.length);
        output.write(bytes);
        output.flush();
    }

    public String read() throws IOException {

        int length = input.readInt();

        validateLength(length);

        byte[] bytes = new byte[length];
        input.readFully(bytes);

        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void validateLength(int length) throws IOException {
        if (length < 0 || length > MAX_MESSAGE_SIZE) {
            throw new IOException("Invalid message size: " + length);
        }
    }

    @Override
    public void close() throws IOException {
        input.close();
        output.close();
        socket.close();
    }
}