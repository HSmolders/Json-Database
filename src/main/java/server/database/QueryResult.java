package server.database;

import com.google.gson.JsonElement;
import protocol.RequestResponse;

public record QueryResult(Status status, JsonElement data) {

    public enum Status {
        SUCCESS,
        KEY_NOT_FOUND,
        IO_ERROR
    }

    public static QueryResult success() {
        return new QueryResult(Status.SUCCESS, null);
    }

    public static QueryResult success(JsonElement data) {
        return new QueryResult(Status.SUCCESS, data);
    }

    public static QueryResult notFound() {
        return new QueryResult(Status.KEY_NOT_FOUND, null);
    }

    public static QueryResult ioError() {
        return new QueryResult(Status.IO_ERROR, null);
    }

}

