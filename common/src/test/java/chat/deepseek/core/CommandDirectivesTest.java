package chat.deepseek.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandDirectivesTest {

    private static final List<String> WL = List.of("time", "weather");

    @Test
    void extractsAndRemovesBlock() {
        String reply = "好的，马上。\n```mc:command\n/time set day\n```\n完成。";
        CommandDirectives.Result r = CommandDirectives.extract(reply, WL, 2);
        assertEquals(List.of("time set day"), r.commands);
        assertTrue(r.rejected.isEmpty());
        assertFalse(r.text.contains("mc:command"));
        assertTrue(r.text.contains("好的"));
        assertTrue(r.text.contains("完成"));
    }

    @Test
    void rejectsCommandsOutsideWhitelist() {
        String reply = "```mc:command\n/give @p diamond 1\n/time set night\n```";
        CommandDirectives.Result r = CommandDirectives.extract(reply, WL, 4);
        assertEquals(List.of("time set night"), r.commands);
        assertEquals(List.of("give @p diamond 1"), r.rejected);
    }

    @Test
    void hardBlocksDangerousCommandsEvenWhenWhitelisted() {
        String reply = "```mc:command\n/op Steve\n/stop\n/reload\n```";
        CommandDirectives.Result r = CommandDirectives.extract(reply, List.of("op", "stop", "reload"), 8);
        assertTrue(r.commands.isEmpty());
        assertEquals(3, r.rejected.size());
    }

    @Test
    void enforcesMaxCommands() {
        String reply = "```mc:command\n/time set day\n/time set night\n/weather clear\n```";
        CommandDirectives.Result r = CommandDirectives.extract(reply, WL, 2);
        assertEquals(2, r.commands.size());
        assertEquals(1, r.rejected.size());
    }

    @Test
    void emptyWhitelistBlocksEverything() {
        String reply = "```mc:command\n/time set day\n```";
        CommandDirectives.Result r = CommandDirectives.extract(reply, List.of(), 4);
        assertTrue(r.commands.isEmpty());
        assertEquals(1, r.rejected.size());
    }

    @Test
    void unclosedBlockFallsBackToLineExtraction() {
        String reply = "看这个 ```mc:command\n/time set day";
        CommandDirectives.Result r = CommandDirectives.extract(reply, WL, 2);
        assertEquals(List.of("time set day"), r.commands);
        assertTrue(r.text.contains("mc:command"));
    }

    @Test
    void standaloneSlashLineIsExecuted() {
        String reply = "好的，我这就改。\n/time set night\n完成";
        CommandDirectives.Result r = CommandDirectives.extract(reply, WL, 2);
        assertEquals(List.of("time set night"), r.commands);
        assertFalse(r.text.contains("/time"));
    }

    @Test
    void protocolMentionsWhitelist() {
        assertTrue(CommandDirectives.protocol(WL).contains("time"));
    }
}