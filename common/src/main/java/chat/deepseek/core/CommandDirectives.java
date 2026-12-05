package chat.deepseek.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts ```mc:command blocks from a model answer and validates them against
 * the configured whitelist.
 */
public final class CommandDirectives {

    public static final String TAG = "mc:command";

    private static final Pattern BLOCK =
            Pattern.compile("\u0060\u0060\u0060" + TAG + "\\s*\\r?\\n?(.*?)\\u0060\\u0060\u0060", Pattern.DOTALL);

    /** Never executed, even when the whitelist mentions them. */
    private static final Set<String> HARD_BLOCK = Set.of(
            "op", "deop", "stop", "kick", "ban", "pardon", "whitelist", "reload", "restart", "shutdown");

    private CommandDirectives() {
    }

    public static final class Result {
        public final String text;
        public final List<String> commands;
        public final List<String> rejected;

        public Result(String text, List<String> commands, List<String> rejected) {
            this.text = text;
            this.commands = commands;
            this.rejected = rejected;
        }
    }

    public static Result extract(String reply, List<String> whitelist, int maxCommands) {
        List<String> commands = new ArrayList<>();
        List<String> rejected = new ArrayList<>();
        if (reply == null) {
            return new Result("", commands, rejected);
        }
        StringBuilder clean = new StringBuilder();
        Matcher matcher = BLOCK.matcher(reply);
        int last = 0;
        while (matcher.find()) {
            clean.append(reply, last, matcher.start());
            last = matcher.end();
            for (String raw : matcher.group(1).split("\\R")) {
                String command = raw.strip();
                if (command.startsWith("/")) {
                    command = command.substring(1).strip();
                }
                if (command.isEmpty()) {
                    continue;
                }
                String root = rootOf(command);
                boolean whitelisted = whitelist != null
                        && whitelist.stream().anyMatch(entry -> entry != null && entry.strip().equalsIgnoreCase(root));
                if (!whitelisted || HARD_BLOCK.contains(root)) {
                    rejected.add(command);
                } else if (commands.size() >= Math.max(0, maxCommands)) {
                    rejected.add(command);
                } else {
                    commands.add(command);
                }
            }
        }
        clean.append(reply.substring(last));
        String text = clean.toString().replaceAll("\\n{3,}", "\n\n").strip();

        // Fallback: a standalone line that starts with "/" also counts as a command.
        if (commands.isEmpty() && rejected.isEmpty()) {
            StringBuilder rest = new StringBuilder();
            for (String line : text.split("\\R")) {
                String trimmed = line.strip();
                if (trimmed.startsWith("/") && trimmed.length() > 1 && trimmed.length() < 120) {
                    String command = trimmed.substring(1).strip();
                    String root = rootOf(command);
                    boolean whitelisted = whitelist != null
                            && whitelist.stream().anyMatch(entry -> entry != null && entry.strip().equalsIgnoreCase(root));
                    if (!whitelisted || HARD_BLOCK.contains(root)) {
                        rejected.add(command);
                    } else if (commands.size() >= Math.max(0, maxCommands)) {
                        rejected.add(command);
                    } else {
                        commands.add(command);
                    }
                } else if (!trimmed.isEmpty()) {
                    rest.append(line).append('\n');
                }
            }
            if (!commands.isEmpty() || !rejected.isEmpty()) {
                text = rest.toString().strip();
            }
        }
        return new Result(text, commands, rejected);
    }

    public static String rootOf(String command) {
        String trimmed = command.strip();
        int space = trimmed.indexOf(' ');
        String root = space < 0 ? trimmed : trimmed.substring(0, space);
        return root.toLowerCase(Locale.ROOT);
    }

    /** System prompt fragment that teaches the model the protocol. */
    public static String protocol(List<String> whitelist) {
        String allowed = whitelist == null || whitelist.isEmpty() ? "（无）" : String.join(", ", whitelist);
        return "你可以执行服务器指令。当玩家要求改变时间、天气等操作时，你必须直接执行，不要只描述。\n"
                + "执行方式：单独输出一个代码块，一行一条命令，例如把时间改为夜晚：\n"
                + "```" + TAG + "\n/time set night\n```\n"
                + "允许的指令根：" + allowed + "。不要编造未列出的指令，不要在代码块外重复命令。";
    }
}