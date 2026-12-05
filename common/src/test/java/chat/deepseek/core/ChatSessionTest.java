package chat.deepseek.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatSessionTest {

    private final UUID player = UUID.randomUUID();

    @Test
    void historyIsTrimmedToConfiguredSize() {
        ChatSession session = new ChatSession();
        session.append(player, "user", "a", 4);
        session.append(player, "assistant", "b", 4);
        session.append(player, "user", "c", 4);
        session.append(player, "assistant", "d", 4);
        session.append(player, "user", "e", 4);

        List<ApiModels.Message> history = session.history(player);
        // Trimmed to 4, then the leading assistant turn is dropped so the
        // history always starts with a user message.
        assertEquals(3, history.size());
        assertEquals("user", history.get(0).role);
        assertEquals("c", history.get(0).content);
        assertEquals("e", history.get(2).content);
    }

    @Test
    void historyNeverStartsWithAssistant() {
        ChatSession session = new ChatSession();
        session.append(player, "user", "a", 10);
        session.append(player, "assistant", "b", 10);
        session.append(player, "user", "c", 10);
        session.append(player, "assistant", "d", 10);

        List<ApiModels.Message> history = session.history(player);
        assertEquals("user", history.get(0).role);
    }

    @Test
    void clearRemovesHistory() {
        ChatSession session = new ChatSession();
        session.append(player, "user", "a", 10);
        session.clear(player);
        assertTrue(session.history(player).isEmpty());
        assertEquals(0, session.size(player));
    }

    @Test
    void zeroHistoryKeepsNothing() {
        ChatSession session = new ChatSession();
        session.append(player, "user", "a", 0);
        assertTrue(session.history(player).isEmpty());
    }
}
