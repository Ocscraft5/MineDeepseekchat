package chat.deepseek.core;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Assembles system prompt + per message prefix + history + the new user message. */
public final class PromptBuilder {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private PromptBuilder() {
    }

    public static List<ApiModels.Message> build(ConfigModel config,
                                                List<ApiModels.Message> history,
                                                String playerName,
                                                String world,
                                                String userInput) {
        return build(config, history, playerName, world, userInput, null);
    }

    /**
     * @param systemExtra optional extra system message (position, command protocol,
     *                    entity context); inserted right after the system prompt.
     */
    public static List<ApiModels.Message> build(ConfigModel config,
                                                List<ApiModels.Message> history,
                                                String playerName,
                                                String world,
                                                String userInput,
                                                String systemExtra) {
        List<ApiModels.Message> messages = new ArrayList<>();
        if (config.systemPrompt != null && !config.systemPrompt.isBlank()) {
            messages.add(ApiModels.Message.system(config.systemPrompt.strip()));
        }
        if (systemExtra != null && !systemExtra.isBlank()) {
            messages.add(ApiModels.Message.system(systemExtra.strip()));
        }
        if (history != null && !history.isEmpty()) {
            messages.addAll(history);
        }
        String text = applyPrefix(config.messagePrefix, playerName, world, config.maxInputChars) + userInput.strip();
        messages.add(ApiModels.Message.user(text));
        return messages;
    }

    /** Expands {@code {player}}, {@code {time}} and {@code {world}} placeholders. */
    public static String applyPrefix(String prefix, String playerName, String world, int maxInputChars) {
        if (prefix == null || prefix.isBlank()) {
            return "";
        }
        String expanded = prefix
                .replace("{player}", playerName == null ? "玩家" : playerName)
                .replace("{time}", LocalTime.now().format(TIME))
                .replace("{world}", world == null ? "未知" : world);
        int limit = Math.max(16, maxInputChars / 2);
        if (expanded.length() > limit) {
            expanded = expanded.substring(0, limit);
        }
        return expanded + " ";
    }

    public static String truncate(String input, int maxChars, StringBuilder notice) {
        if (input == null) {
            return "";
        }
        String trimmed = input.strip();
        if (trimmed.length() <= maxChars) {
            return trimmed;
        }
        if (notice != null) {
            notice.append(maxChars);
        }
        return trimmed.substring(0, maxChars);
    }
}
