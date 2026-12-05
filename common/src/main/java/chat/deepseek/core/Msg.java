package chat.deepseek.core;

/** A message to display: either a translation key or a literal text. */
public final class Msg {

    public final String key;
    public final Object[] args;

    private Msg(String key, Object[] args) {
        this.key = key;
        this.args = args == null ? new Object[0] : args;
    }

    public static Msg of(String key, Object... args) {
        return new Msg(key, args);
    }

    /** Plain text that must not be translated (model output, command names...). */
    public static Msg literal(String text) {
        return new Msg(null, new Object[]{text == null ? "" : text});
    }

    public boolean isLiteral() {
        return key == null;
    }
}
