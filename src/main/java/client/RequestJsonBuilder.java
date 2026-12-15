package client;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

public class RequestJsonBuilder {

    private RequestJsonBuilder() {}

    public static String from(CommandLineArguments cla) throws InvalidArgumentException {

        return cla.isFile() ? fromFile(cla.getFileName()) : fromArguments(cla);
    }

    private static String fromFile(String fileName) throws InvalidArgumentException {

        try {
            Path path = Path.of("data", "requests", fileName);

            return Files.readString(path);
        } catch (IOException | InvalidPathException e) {
            throw new InvalidArgumentException("Cannot read request file: " + e.getMessage());
        }
    }

    private static String fromArguments(CommandLineArguments cla) {
        JsonObject object = new JsonObject();

        object.addProperty("type", cla.getType());

        if (cla.getKey() != null)
            object.addProperty("key", cla.getKey());

        if (cla.getValue() != null)
            object.addProperty("value", cla.getValue());

        return object.toString();
    }
}
