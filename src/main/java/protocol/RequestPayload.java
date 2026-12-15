package protocol;

public class RequestPayload {
    private final String type;
    private final String key;
    private final String value;

    private RequestPayload(String type, String key, String value) {
        this.type = type;
        this.key = key;
        this.value = value;
    }

    public String getType() {
        return type;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public static RequestPayload get(String key) {
        return new RequestPayload("get", key, null);
    }

    public static RequestPayload set(String key, String value) {
        return new RequestPayload("set", key, value);
    }

    public static RequestPayload delete(String key) {
        return new RequestPayload("delete", key, null);
    }

    public static RequestPayload exit() {
        return new RequestPayload("exit", null, null);
    }
}
