package server.request;

import protocol.RequestPayload;

public final class RequestCommandFactory {

    private RequestCommandFactory() {}

    public static Request from(RequestPayload payload) {

        return switch(payload.getType()) {
            case "get" -> new GetRequest(payload.getKey());
            case "set" -> new SetRequest(payload.getKey(), payload.getValue());
            case "delete" -> new DeleteRequest(payload.getKey());
            case "exit" -> new ExitRequest();
            default -> new InvalidRequest();
        };
    }
}
