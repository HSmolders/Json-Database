package server.request;

import com.google.gson.JsonObject;
import protocol.RequestResponse;
import server.database.Database;

public record DeleteRequest(String key) implements Request {

    @Override
    public RequestResponse execute(Database database) {

        return RequestResponse.from(database.delete(key));
    }
}
