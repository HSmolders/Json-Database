package server.database;

import com.google.gson.Gson;
import com.google.gson.JsonIOException;
import com.google.gson.JsonObject;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.function.Function;

import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class Database {

    private final Path path;
    private final Gson gson = new Gson();

    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    private final Lock readLock = lock.readLock();
    private final Lock writeLock = lock.writeLock();

    public Database(Path path) {

        this.path = path;

        try {
            Files.createDirectories(path.toAbsolutePath().getParent());
            if (!Files.exists(path)) {
                Files.writeString(path, "{}", StandardOpenOption.CREATE_NEW);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public QueryResult get(String key) {

        readLock.lock();
        try {
            JsonObject json = readDatabase();
            return json.has(key)
                    ? QueryResult.success(json.get(key))
                    : QueryResult.notFound();

        } catch (UncheckedIOException | JsonIOException e) {
            return QueryResult.ioError();
        } finally {
            readLock.unlock();
        }
    }

    public QueryResult set(String key, String value) {

        return modifyDatabase(json -> {
            json.addProperty(key, value);
            return QueryResult.success();
        });
    }

    public QueryResult delete(String key) {

        return modifyDatabase(json -> {
                if (!json.has(key)) {
                    return QueryResult.notFound();
                }

                json.remove(key);
                return QueryResult.success();
        });
    }

    private JsonObject readDatabase() {
        try (BufferedReader reader = Files.newBufferedReader(this.path)) {
            return gson.fromJson(reader, JsonObject.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void writeDatabase(JsonObject data) {
        try (BufferedWriter writer = Files.newBufferedWriter(this.path)) {
            gson.toJson(data, writer);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private QueryResult modifyDatabase(Function<JsonObject, QueryResult> operation) {

        writeLock.lock();
        try {
            JsonObject json = readDatabase();

            QueryResult result = operation.apply(json);

            if (result.status() == QueryResult.Status.SUCCESS) {
                writeDatabase(json);
            }

            return result;

        } catch (UncheckedIOException | JsonIOException e) {
            System.err.println(e.getMessage());
            return QueryResult.ioError();
        } finally {
            writeLock.unlock();
        }
    }
}
