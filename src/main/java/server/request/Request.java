package server.request;

import com.google.gson.JsonObject;
import protocol.RequestResponse;
import server.database.Database;

public sealed interface Request
        permits GetRequest, SetRequest, DeleteRequest, ExitRequest, InvalidRequest {

    public RequestResponse execute(Database database);
}
