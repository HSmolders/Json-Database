package protocol;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public class RequestPayloadFactoryTest {

    @ParameterizedTest
    @CsvSource({
            "set, language, Java",
            "get, language,",
            "delete, language,",
            "exit,,"
    })
    void createsValidPayload(String type, String key, String value) {
        // Arrange & Act

        RequestPayload payload = RequestPayloadFactory.from(type, key, value);
        // Assert
        assertEquals(type, payload.getType());
        assertEquals(key, payload.getKey());
        assertEquals(value, payload.getValue());
    }

    @ParameterizedTest
    @CsvSource({
            "set, language,",
            "set,, Java",
            "set,,",
            "get, language, Java",
            "get,, Java",
            "get,,",
            "delete, language, Java",
            "delete,, Java",
            "delete,,",
            "exit, language, Java",
            "exit, language,",
            "exit,,Java"
    })
    void rejectsInvalidFieldCombinations(String type, String key, String value) {
        // Act & Assert
        assertThrows(InvalidPayloadException.class,
                () -> RequestPayloadFactory.from(type, key, value));
    }

    @ParameterizedTest
    @ValueSource(strings = {"update", "SET", "", " "})
    void rejectsUnsupportedCommandTypes(String type) {

        Exception thrown = assertThrows(InvalidPayloadException.class,
                            () -> RequestPayloadFactory.from(type, null, null));

        assertEquals("Invalid payload type: " + type, thrown.getMessage());
    }
}
