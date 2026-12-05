package chat.deepseek.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplyChunkerTest {

    @Test
    void blankReplyProducesNothing() {
        assertTrue(ReplyChunker.chunk(null).isEmpty());
        assertTrue(ReplyChunker.chunk("   ").isEmpty());
    }

    @Test
    void shortReplyStaysWhole() {
        List<String> parts = ReplyChunker.chunk("你好，这是回复。");
        assertEquals(1, parts.size());
        assertEquals("你好，这是回复。", parts.get(0));
    }

    @Test
    void longReplyIsSplitIntoChatSizedParts() {
        String reply = "这是一段很长的回复。".repeat(300);
        List<String> parts = ReplyChunker.chunk(reply, 200, 6);
        assertFalse(parts.isEmpty());
        assertTrue(parts.size() <= 6);
        for (String part : parts) {
            assertTrue(part.length() <= 210, "part too long: " + part.length());
        }
        assertTrue(parts.get(parts.size() - 1).contains("回复已截断"));
    }

    @Test
    void newlinesBecomeSeparateParts() {
        List<String> parts = ReplyChunker.chunk("第一行\n第二行\n\n第三行");
        assertEquals(3, parts.size());
        assertEquals("第一行", parts.get(0));
        assertEquals("第三行", parts.get(2));
    }
}
