package protocol;

import server.database.QueryResult;

public class RequestResponse {

    private final String response;
    private final String value;
    private final String reason;

    private RequestResponse(String response, String value, String reason) {
        this.response = response;
        this.value = value;
        this.reason = reason;
    }

    public static RequestResponse ok() {
        return new RequestResponse("OK", null, null);
    }

    public static RequestResponse ok(String value) {
        return new RequestResponse("OK", value, null);
    }

    public static RequestResponse error(String reason) {
        return new RequestResponse("ERROR", null, reason);
    }

    public static RequestResponse from(QueryResult result) {
        return switch (result.status()) {
            case SUCCESS -> result.data() != null
                    ? ok(result.data().getAsString())
                    : ok();
            case KEY_NOT_FOUND -> error("No such key");
            case IO_ERROR -> error("Database I/O error");
        };
    }
}
