package chat.deepseek.core;

import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import javax.net.ssl.SSLException;

/** Turns transport and API failures into translatable chat messages. */
public final class Errors {

    private Errors() {
    }

    public static Msg friendly(Throwable throwable) {
        Throwable t = unwrap(throwable);
        if (t instanceof ApiException api) {
            return friendlyApi(api);
        }
        if (t instanceof HttpTimeoutException || t instanceof HttpConnectTimeoutException) {
            return Msg.of(Messages.ERROR_TIMEOUT);
        }
        if (t instanceof ConnectException || t instanceof UnknownHostException) {
            return Msg.of(Messages.ERROR_NETWORK);
        }
        if (t instanceof SSLException) {
            return Msg.of(Messages.ERROR_SSL);
        }
        return Msg.of(Messages.ERROR_GENERIC, safeMessage(t));
    }

    private static Msg friendlyApi(ApiException e) {
        int status = e.status();
        if (status == 0) {
            if ("no_key".equals(e.type())) {
                return Msg.of(Messages.MSG_NO_KEY);
            }
            if ("network".equals(e.type()) && e.getCause() != null) {
                return friendly(e.getCause());
            }
            return Msg.of(Messages.ERROR_GENERIC, safeMessage(e));
        }
        if (status == 400) {
            return Msg.of(Messages.ERROR_BAD_REQUEST, safeMessage(e));
        }
        if (status == 401 || status == 403) {
            return Msg.of(Messages.ERROR_AUTH);
        }
        if (status == 402) {
            return Msg.of(Messages.ERROR_BALANCE);
        }
        if (status == 404) {
            return Msg.of(Messages.ERROR_NOT_FOUND);
        }
        if (status == 429) {
            return Msg.of(Messages.ERROR_RATE);
        }
        if (status >= 500) {
            return Msg.of(Messages.ERROR_SERVER, status);
        }
        return Msg.of(Messages.ERROR_GENERIC, safeMessage(e));
    }

    public static Throwable unwrap(Throwable t) {
        Throwable current = t;
        while ((current instanceof CompletionException || current instanceof ExecutionException)
                && current.getCause() != null) {
            current = current.getCause();
        }
        return current;
    }

    private static String safeMessage(Throwable t) {
        String m = t.getMessage();
        return m == null || m.isBlank() ? t.getClass().getSimpleName() : m;
    }
}
