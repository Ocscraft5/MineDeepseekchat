package chat.deepseek.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PromptBuilderTest {

    @Test
    void systemPromptGoesFirstAndUserLast() {
        ConfigModel config = new ConfigModel();
        config.systemPrompt = "你是助手";
        config.messagePrefix = "玩家{player}在世界{world}问：";

        List<ApiModels.Message> messages = PromptBuilder.build(
                config, List.of(ApiModels.Message.user("旧问题")), "Steve", "主世界", "今天天气如何");

        assertEquals(3, messages.size());
        assertEquals("system", messages.get(0).role);
        assertEquals("user", messages.get(1).role);
        assertEquals("user", messages.get(2).role);
        assertTrue(messages.get(2).content.contains("Steve"));
        assertTrue(messages.get(2).content.contains("主世界"));
        assertTrue(messages.get(2).content.endsWith("今天天气如何"));
    }

    @Test
    void emptySystemPromptIsSkipped() {
        ConfigModel config = new ConfigModel();
        config.systemPrompt = "";
        config.messagePrefix = "";
        List<ApiModels.Message> messages = PromptBuilder.build(config, null, "Alex", "末地", "hi");
        assertEquals(1, messages.size());
        assertEquals("hi", messages.get(0).content);
    }

    @Test
    void truncateAddsNotice() {
        StringBuilder notice = new StringBuilder();
        String result = PromptBuilder.truncate("x".repeat(50), 10, notice);
        assertEquals(10, result.length());
        assertTrue(notice.toString().contains("10"), notice.toString());
    }
}