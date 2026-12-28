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

public class DatabaseConcurrencyTest {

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

    private void runConcurrently(List<Runnable> tasks) throws Exception {
        CountDownLatch startGate = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(4);
        List<Future<Void>> futures = new ArrayList<>();

        try {
            for (Runnable task : tasks) {
                futures.add(executor.submit(() -> {
                    startGate.await();
                    task.run();
                    return null;
                }));
            }

            startGate.countDown();

            for (Future<Void> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS),
                    "Executor failed to terminate");
        }
    }

    @Test
    void concurrentWritesDoNotLoseUpdates() throws Exception {

        List<Runnable> tasks = new ArrayList<>();

        JsonObject expected = new JsonObject();

        for (int i = 0; i < 200; i++) {
            final String entry = Integer.toString(i);
            expected.addProperty(entry, entry);

            tasks.add(() -> {
                QueryResult result = database.set(entry, entry);
                assertEquals(QueryResult.Status.SUCCESS, result.status());
            });
        }

        runConcurrently(tasks);
        assertEquals(expected, readPersistedState());
    }

    @Test
    void concurrentReadsAndWritesMaintainConsistency() throws Exception {

        List<Runnable> tasks = new ArrayList<>();

        JsonObject expected = new JsonObject();
        expected.addProperty("language", "Assembly");

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        tasks.add(() -> {
            for (int i = 0; i < 100; i++) {
                String entry = i % 2 == 0 ? "Java" : "Assembly";
                QueryResult result = database.set("language", entry);
                assertEquals(QueryResult.Status.SUCCESS, result.status());
            }
        });

        Set<String> allowedValues = Set.of("Java", "Assembly");

        for (int reader = 0; reader < 3; reader++) {
            tasks.add(() -> {
                for (int i = 0; i < 100; i++) {
                    QueryResult result = database.get("language");

                    assertEquals(QueryResult.Status.SUCCESS, result.status());
                    assertNotNull(result.data());
                    assertTrue(allowedValues.contains(result.data().getAsString()));
                }
            });
        }

        runConcurrently(tasks);
        assertEquals(expected, readPersistedState());
    }

    @Test
    void concurrentSetsAndDeletesMaintainConsistency() throws Exception {

        List<Runnable> tasks = new ArrayList<>();

        JsonObject initial = new JsonObject();
        JsonObject expected = new JsonObject();

        for (int i = 0; i < 100; i++) {
            String value = Integer.toString(i);

            initial.addProperty("old-" + i, value);
            expected.addProperty("new-" + i, value);
        }

        populateWith(initial.toString());

        for (int worker = 0; worker < 2; worker++) {
            int start = worker * 50;
            int end = start + 50;

            tasks.add(() -> {
                for (int i = start; i < end; i++) {
                    QueryResult result = database.delete("old-" + i);
                    assertEquals(QueryResult.Status.SUCCESS, result.status());
                }
            });
        }

        for (int worker = 0; worker < 2; worker++) {
            int start = worker * 50;
            int end = start + 50;

            tasks.add(() -> {
                for (int i = start; i < end; i++) {
                    QueryResult result = database.set("new-" + i, Integer.toString(i));
                    assertEquals(QueryResult.Status.SUCCESS, result.status());
                }
            });
        }

        runConcurrently(tasks);
        assertEquals(expected, readPersistedState());
    }

    @Test
    void concurrentReadsAndDeletesMaintainConsistency() throws Exception {

        List<Runnable> tasks = new ArrayList<>();

        JsonObject expected = new JsonObject();

        populateWith("""
                {
                    "language": "Java"
                }
                """);

        tasks.add(() -> {
            for (int i = 0; i < 100; i++) {
                QueryResult result = i % 2 == 0
                        ? database.set("language", "Java")
                        : database.delete("language");
                assertEquals(QueryResult.Status.SUCCESS, result.status());
            }
        });

        for (int reader = 0; reader < 3; reader++) {
            tasks.add(() -> {
                for (int i = 0; i < 100; i++) {
                    QueryResult result = database.get("language");
                    switch (result.status()) {
                        case SUCCESS -> {
                            assertNotNull(result.data());
                            assertEquals("Java", result.data().getAsString());
                        }
                        case KEY_NOT_FOUND -> assertNull(result.data());
                        default -> fail("Unexpected query status: " + result.status());
                    }
                }
            });
        }
        runConcurrently(tasks);
        assertEquals(expected, readPersistedState());
    }
}