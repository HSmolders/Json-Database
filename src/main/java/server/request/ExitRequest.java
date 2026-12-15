package server.request;

import protocol.RequestResponse;
import server.database.Database;

public record ExitRequest() implements Request {

    @Override
    public RequestResponse execute(Database database) {

        return RequestResponse.ok();
    }
}
