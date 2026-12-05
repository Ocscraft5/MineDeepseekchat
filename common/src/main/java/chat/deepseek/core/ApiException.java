package chat.deepseek.core;

/** Failure returned by the API or by the transport layer. */
public class ApiException extends RuntimeException {

    private final int status;
    private final String type;

    public ApiException(int status, String type, String message) {
        super(message);
        this.status = status;
        this.type = type;
    }

    public ApiException(int status, String type, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.type = type;
    }

    /** HTTP status, or 0 when the request never completed. */
    public int status() {
        return status;
    }

    /** Machine readable type such as {@code no_key}, {@code network} or the API error type. */
    public String type() {
        return type;
    }
}
