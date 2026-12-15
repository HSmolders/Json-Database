package server.request;

import protocol.RequestResponse;
import server.database.Database;

public record SetRequest(String key, String value) implements Request {

    @Override
    public RequestResponse execute(Database database) {

        return RequestResponse.from(database.set(key, value));
    }
}
