package server;

import com.google.gson.JsonObject;
import server.database.Database;
import server.request.*;
import protocol.RequestResponse;

public class RequestHandler {
    private final Database data;

    public RequestHandler(Database data) {
        this.data = data;
    }

    public RequestResponse handle(Request request) {

        return request.execute(data);
    }
}
