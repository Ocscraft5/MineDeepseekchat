package chat.deepseek.core;

/** Parses #AARRGGBB colour strings. */
public final class Colors {

    private Colors() {
    }

    public static int parseArgb(String value, int fallback) {
        if (value == null) {
            return fallback;
        }
        String text = value.strip();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }
        if (!text.matches("[0-9a-fA-F]{6,8}")) {
            return fallback;
        }
        try {
            long parsed = Long.parseLong(text, 16);
            if (text.length() == 6) {
                return (int) (0xFF000000L | parsed);
            }
            return (int) parsed;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
