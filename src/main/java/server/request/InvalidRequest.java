package server.request;

import protocol.RequestResponse;
import server.database.Database;

public record InvalidRequest() implements Request {

    @Override
    public RequestResponse execute(Database database) {

        return RequestResponse.error("Invalid request");
    }
}
