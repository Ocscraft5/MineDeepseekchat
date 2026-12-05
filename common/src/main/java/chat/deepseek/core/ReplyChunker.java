package chat.deepseek.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits an answer into chat sized pieces. Vanilla chat lines are limited, and a
 * single huge component is rendered as one unreadable block, so replies are sent
 * as several short messages instead.
 */
public final class ReplyChunker {

    public static final int DEFAULT_MAX_LENGTH = 200;
    public static final int DEFAULT_MAX_PARTS = 6;

    private ReplyChunker() {
    }

    public static List<String> chunk(String reply) {
        return chunk(reply, DEFAULT_MAX_LENGTH, DEFAULT_MAX_PARTS);
    }

    public static List<String> chunk(String reply, int maxLength, int maxParts) {
        List<String> parts = new ArrayList<>();
        if (reply == null || reply.isBlank()) {
            return parts;
        }
        String normalized = reply.replace("\r\n", "\n").replace('\r', '\n').strip();
        for (String paragraph : normalized.split("\n+")) {
            String text = paragraph.strip();
            if (text.isEmpty()) {
                continue;
            }
            while (text.length() > maxLength) {
                int cut = lastBreak(text, maxLength);
                parts.add(text.substring(0, cut).strip());
                text = text.substring(cut).strip();
                if (parts.size() >= maxParts) {
                    break;
                }
            }
            if (parts.size() >= maxParts) {
                break;
            }
            if (!text.isEmpty()) {
                parts.add(text);
            }
        }
        if (parts.size() > maxParts) {
            parts = new ArrayList<>(parts.subList(0, maxParts));
        }
        if (parts.size() == maxParts && reply.length() > totalLength(parts)) {
            int last = parts.size() - 1;
            parts.set(last, parts.get(last) + "...(回复已截断)");
        }
        return parts;
    }

    private static int totalLength(List<String> parts) {
        int sum = 0;
        for (String part : parts) {
            sum += part.length();
        }
        return sum;
    }

    /** Prefer punctuation, then whitespace, then a hard cut. */
    private static int lastBreak(String text, int maxLength) {
        int window = Math.min(maxLength, text.length() - 1);
        for (int i = window; i > window / 2; i--) {
            char c = text.charAt(i - 1);
            if (c == '。' || c == '！' || c == '？' || c == '；' || c == '.' || c == '!' || c == '?' || c == ';') {
                return i;
            }
        }
        for (int i = window; i > window / 2; i--) {
            if (Character.isWhitespace(text.charAt(i - 1))) {
                return i;
            }
        }
        return window;
    }
}
