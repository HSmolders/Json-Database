package protocol;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RequestPayloadParserTest {

    private void assertInvalidPayload(String json, String expectedMessage) {
        InvalidPayloadException thrown = assertThrows(
                InvalidPayloadException.class,
                () -> RequestPayloadParser.from(json));

        assertEquals(expectedMessage, thrown.getMessage());
    }

    @Test
    void rejectsMissingType() {
        // Arrange
        String missingTypeRequest = """
                {
                    "key": "language",
                    "value": "Java"
                }
                """;

        assertInvalidPayload(missingTypeRequest, "type is required");
    }

    @Test
    void parsesValidSetRequest() {
        // Arrange
        String setRequest = """
                {
                    "type": "set",
                    "key": "language",
                    "value": "Java"
                }
                """;

        // Act
        RequestPayload payload = RequestPayloadParser.from(setRequest);

        // Assert
        assertEquals("set", payload.getType());
        assertEquals("language", payload.getKey());
        assertEquals("Java", payload.getValue());
    }

    @Test
    void parsesValidGetRequest() {
        // Arrange
        String setRequest = """
                {
                    "type": "get",
                    "key": "language"
                }
                """;

        // Act
        RequestPayload payload = RequestPayloadParser.from(setRequest);

        // Assert
        assertEquals("get", payload.getType());
        assertEquals("language", payload.getKey());
        assertNull(payload.getValue());
    }

    @Test
    void parsesValidDeleteRequest() {
        // Arrange
        String setRequest = """
                {
                    "type": "delete",
                    "key": "language"
                }
                """;

        // Act
        RequestPayload payload = RequestPayloadParser.from(setRequest);

        // Assert
        assertEquals("delete", payload.getType());
        assertEquals("language", payload.getKey());
        assertNull(payload.getValue());
    }

    @Test
    void parsesValidExitRequest() {
        // Arrange
        String setRequest = """
                {
                    "type": "exit"
                }
                """;

        // Act
        RequestPayload payload = RequestPayloadParser.from(setRequest);

        // Assert
        assertEquals("exit", payload.getType());
        assertNull(payload.getKey());
        assertNull(payload.getValue());
    }



    @ParameterizedTest
    @ValueSource(strings = {"type", "key", "value"})
    void rejectsNonStringField(String field) {
        JsonObject payload = new JsonObject();

        payload.addProperty("type", "set");
        payload.addProperty("key", "language");
        payload.addProperty("value", "java");

        payload.addProperty(field, 42);
        // Act & Assert
        assertInvalidPayload(payload.toString(), field + " must be a string");
    }

    @ParameterizedTest
    @ValueSource(strings = {"type", "key", "value"})
    void rejectsNulField(String field) {
        JsonObject payload = new JsonObject();

        payload.addProperty("type", "set");
        payload.addProperty("key", "language");
        payload.addProperty("value", "java");

        payload.add(field, JsonNull.INSTANCE);
        // Act & Assert
        assertInvalidPayload(payload.toString(), field + " must be a string");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"type\": \"exit\"",
                            "{\"type\": \"exit\",}",
                            "{type: \"exit\"}", "{\"type\": \"exit\"} garbage",
                            ""})
    void rejectsMalformedJson(String jsonPayload) {

        assertInvalidPayload(jsonPayload, "Invalid JSON Payload");
    }

    @ParameterizedTest
    @ValueSource(strings = {"42", "true", "\"hello\"", "null", "[]"})
    void rejectsNonJsonObject(String jsonPayload) {

        assertInvalidPayload(jsonPayload, "Invalid JSON Payload");
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "Type", "", "key "})
    void rejectsUnsupportedFields(String field) {

        JsonObject payload = new JsonObject();
        payload.addProperty("type", "exit");

        payload.addProperty(field, "invalid");

        assertInvalidPayload(payload.toString(), "Invalid JSON Payload");
    }
}
