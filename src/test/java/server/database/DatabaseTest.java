package server.database;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

public class DatabaseTest {

    @TempDir
    Path tempDir;

    private Database database;
    private Path path;

    @BeforeEach
    void setUP() {
        path = tempDir.resolve("db.json");
        database = new Database(path);
    }

    private void populateWith(String json) throws IOException {
        Files.writeString(path, json);
    }

    private JsonObject readPersistedState() throws IOException {
        return JsonParser.parseString(Files.readString(path))
                .getAsJsonObject();
    }

    @Test
    void initializesEmptyDatabase() throws IOException {

        assertTrue(Files.exists(path));
        assertEquals("{}", Files.readString(path));
    }

    @Test
    void getReturnsExistingValue() throws IOException {

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        QueryResult result = database.get("language");

        assertEquals(QueryResult.Status.SUCCESS, result.status());
        assertEquals("Java", result.data().getAsString());
    }

    @Test
    void getReturnsKeyNotFound() throws IOException {

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        QueryResult result = database.get("42");

        assertEquals(QueryResult.Status.KEY_NOT_FOUND, result.status());
        assertNull(result.data());
    }

    @Test
    void setSetsCorrectValues() throws IOException {

        String expected = """
                {
                    "language": "Java"
                }
                """;

        QueryResult result = database.set("language", "Java");

        assertEquals(QueryResult.Status.SUCCESS, result.status());
        assertEquals(JsonParser.parseString(expected), readPersistedState());
    }

    @Test
    void setOverwritesExistingValueAndPreservesOtherEntries() throws IOException {

        populateWith("""
                {
                    "language": "Java",
                    "school": "42"
                }
                """);

        String expected = """
                {
                    "language": "Assembly",
                    "school": "42"
                }
                """;

        QueryResult result = database.set("language", "Assembly");
        assertEquals(QueryResult.Status.SUCCESS, result.status());
        assertEquals(JsonParser.parseString(expected), readPersistedState());
    }

    @Test
    void deleteRemovesExistingKey() throws IOException {

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        QueryResult result = database.delete("language");
        assertEquals(QueryResult.Status.SUCCESS, result.status());
        assertNull(result.data());
        assertEquals(new JsonObject(), readPersistedState());
    }

    @Test
    void deletePreservesOtherEntries() throws IOException {

        populateWith("""
                {
                    "language": "Java",
                    "school": "42"
                }
                """);

        String expected = """
                {
                    "school": "42"
                }
                """;

        QueryResult result = database.delete("language");
        assertEquals(QueryResult.Status.SUCCESS, result.status());
        assertNull(result.data());
        assertEquals(JsonParser.parseString(expected), readPersistedState());
    }

    @Test
    void deleteReturnsKeyNotFound() throws IOException {

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        JsonObject previous = readPersistedState();

        QueryResult result = database.delete("42");
        assertEquals(QueryResult.Status.KEY_NOT_FOUND, result.status());
        assertNull(result.data());
        assertEquals(previous, readPersistedState());
    }

    @Test
    void preservesDataAcrossInstances() {

        QueryResult result = database.set("language", "Java");
        assertEquals(QueryResult.Status.SUCCESS, result.status());

        Database secondInstance = new Database(path);
        result = secondInstance.get("language");

        assertEquals(QueryResult.Status.SUCCESS, result.status());
        assertEquals("Java", result.data().getAsString());
    }

    @Test
    void concurrentWritesDoNotLoseUpdates() throws Exception {

        CountDownLatch startGate = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(4);

        List<Future<QueryResult>> futures = new ArrayList<>();

        JsonObject expected = new JsonObject();

        try {
            for (int i = 0; i < 100; i++) {
                final String entry = Integer.toString(i);
                expected.addProperty(entry, entry);

                futures.add(executor.submit(() -> {
                    startGate.await();

                    return database.set(entry, entry);
                }));
            }
            startGate.countDown();

            for  (Future<QueryResult> future : futures) {
                QueryResult result = future.get(5, TimeUnit.SECONDS);
                assertEquals(QueryResult.Status.SUCCESS, result.status());
            }

            assertEquals(expected, readPersistedState());
        } finally {
                executor.shutdownNow();
                assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS),
                        "Executor failed to terminate");
            }
    }

    @Test
    void concurrentReadsAndWritesMaintainConsistency() throws Exception {

        CountDownLatch startGate = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(4);

        List<Future<Void>> futures = new ArrayList<>();

        JsonObject expected = new JsonObject();
        expected.addProperty("language", "Assembly");

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        try {
            futures.add(executor.submit(() -> {
                startGate.await();

                for (int i = 0; i < 100; i++) {
                    String entry = i % 2 == 0 ? "Java" : "Assembly";
                    QueryResult result = database.set("language", entry);
                    assertEquals(QueryResult.Status.SUCCESS, result.status());
                }
                return null;
            }));

            Set<String> allowedValues = Set.of("Java", "Assembly");

            for (int reader = 0; reader < 3; reader++) {
                futures.add(executor.submit(() -> {
                    startGate.await();

                    for (int i = 0; i < 100; i++) {
                        QueryResult result = database.get("language");

                        assertEquals(QueryResult.Status.SUCCESS, result.status());
                        assertNotNull(result.data());
                        assertTrue(allowedValues.contains(result.data().getAsString()));
                    }

                    return null;
                }));
            }

            startGate.countDown();

            for (Future<Void> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }

            assertEquals(expected, readPersistedState());

        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS),
                    "Executor failed to terminate");
        }
    }
}