package chat.deepseek.forge.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Bubbles currently visible on the client. */
public final class BubbleClientState {

    public record Entry(String text, long expiresAt, int argb) {
    }

    private static final Map<Integer, Entry> BUBBLES = new ConcurrentHashMap<>();

    private BubbleClientState() {
    }

    public static void put(int entityId, String text, int durationMillis, int argb) {
        if (text == null || text.isBlank()) {
            return;
        }
        BUBBLES.put(entityId, new Entry(text, System.currentTimeMillis() + Math.max(500, durationMillis), argb));
    }

    public static Entry get(int entityId) {
        Entry entry = BUBBLES.get(entityId);
        if (entry == null) {
            return null;
        }
        if (entry.expiresAt() < System.currentTimeMillis()) {
            BUBBLES.remove(entityId);
            return null;
        }
        return entry;
    }

    public static void clear() {
        BUBBLES.clear();
    }
}
