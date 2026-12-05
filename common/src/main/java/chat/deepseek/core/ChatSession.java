package chat.deepseek.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per player conversation memory. Thread safe; trimmed to the configured size.
 */
public final class ChatSession {

    private static final long IDLE_MILLIS = 30L * 60L * 1000L;

    private final Map<UUID, Deque<ApiModels.Message>> histories = new HashMap<>();
    private final Map<UUID, Long> lastAccess = new HashMap<>();

    public synchronized List<ApiModels.Message> history(UUID player) {
        Deque<ApiModels.Message> deque = histories.get(player);
        if (deque == null || deque.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(deque);
    }

    public synchronized int size(UUID player) {
        Deque<ApiModels.Message> deque = histories.get(player);
        return deque == null ? 0 : deque.size();
    }

    public synchronized void append(UUID player, String role, String content, int maxHistory) {
        lastAccess.put(player, System.currentTimeMillis());
        if (maxHistory <= 0 || content == null) {
            return;
        }
        Deque<ApiModels.Message> deque = histories.computeIfAbsent(player, key -> new ArrayDeque<>());
        deque.addLast(new ApiModels.Message(role, content));
        while (deque.size() > maxHistory) {
            deque.removeFirst();
        }
        // Always keep pairs balanced-ish: drop a leading assistant message.
        while (deque.size() > 1 && "assistant".equals(deque.peekFirst().role)) {
            deque.removeFirst();
        }
    }

    public synchronized void clear(UUID player) {
        histories.remove(player);
        lastAccess.remove(player);
    }

    /** Forgets players that have been idle for more than 30 minutes. */
    public synchronized void sweep() {
        long cutoff = System.currentTimeMillis() - IDLE_MILLIS;
        lastAccess.entrySet().removeIf(entry -> {
            boolean stale = entry.getValue() < cutoff;
            if (stale) {
                histories.remove(entry.getKey());
            }
            return stale;
        });
    }

    public synchronized int trackedPlayers() {
        return histories.size();
    }
}
