package server.request;

import protocol.RequestResponse;
import server.database.Database;

public record GetRequest(String key) implements Request {

    @Override
    public RequestResponse execute(Database database) {

        return RequestResponse.from(database.get(key));
    }
}
