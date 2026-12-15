package protocol;

import client.CommandLineArguments;
import client.InvalidArgumentException;

public class RequestPayloadFactory {

    private RequestPayloadFactory() {}

    public static RequestPayload from(String type, String key, String value) throws InvalidPayloadException {

        return switch(type) {
            case "get" -> {
                if (key == null || value != null) {
                    throw new InvalidPayloadException("GET requires a key and does not accept a value");
                }
                yield RequestPayload.get(key);
            }
            case "set" -> {
                if (key == null || value == null) {
                    throw new InvalidPayloadException("SET requires both a key and a value");
                }
                yield RequestPayload.set(key, value);
            }
            case "delete" -> {
                if (key == null || value != null) {
                    throw new InvalidPayloadException("Delete requires a key and does not accept a value");
                }
                yield RequestPayload.delete(key);
            }
            case "exit" -> {
                if (key != null || value != null) {
                    throw new InvalidPayloadException("EXIT does not accept a key or a value");
                }
                yield RequestPayload.exit();
            }
            default -> throw new InvalidPayloadException("Invalid payload type: " + type);
        };
    }
}
