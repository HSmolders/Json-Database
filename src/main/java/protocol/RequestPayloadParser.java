package protocol;

import client.InvalidArgumentException;
import com.google.gson.*;
import java.util.List;
import java.util.Set;

public class RequestPayloadParser {

    private static final Gson GSON = new GsonBuilder()
            .setStrictness(Strictness.STRICT)
            .create();

    private static final Set<String> ALLOWED_FIELDS =
            Set.of("type", "key", "value");

    private static final Set<String> ALLOWED_TYPES =
            Set.of("get", "set", "delete", "exit");

    private RequestPayloadParser() {}

    public static RequestPayload from(String jsonPayload) throws InvalidPayloadException {

            JsonObject jsonObject = RequestPayloadParser.parse(jsonPayload);

            String type = jsonObject.get("type").getAsString();
            String key = jsonObject.has("key")
                    ? jsonObject.get("key").getAsString()
                    : null;
            String value = jsonObject.has("value")
                    ? jsonObject.get("value").getAsString()
                    : null;

            return RequestPayloadFactory.from(type, key, value);
    }

    private static JsonObject parse(String jsonPayload) throws InvalidPayloadException {
        JsonElement element;
        JsonObject object;

        try {
            element = GSON.fromJson(jsonPayload, JsonElement.class);

            if (element ==  null || !element.isJsonObject()) {
                throw new InvalidPayloadException("Invalid JSON Payload");
            }

            object = element.getAsJsonObject();

            if (!ALLOWED_FIELDS.containsAll(object.keySet())) {
                throw new InvalidPayloadException("Invalid JSON Payload");
            }

            if (!isString(object.get("type"))) {
                throw new InvalidPayloadException("Invalid request type");
            }

            for (String field : List.of("key", "value")) {
                if (object.has(field) && !isString(object.get(field))) {
                    throw new InvalidPayloadException(field + " must be a string");
                }
            }

            return object;

        } catch (JsonSyntaxException e) {
            throw new InvalidPayloadException("Invalid JSON Payload");
        }
    }

    private static boolean isString(JsonElement element) {
        return element != null
                && element.isJsonPrimitive()
                && element.getAsJsonPrimitive().isString();
    }
}
