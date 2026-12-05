package chat.deepseek.core;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Orchestrates chat and entity interactions: validation, cooldown, history,
 * async call, and delivery on the server thread.
 */
public final class ChatService {

    private final ChatPlatform platform;
    private final ChatSession sessions = new ChatSession();
    private final DeepSeekClient client = new DeepSeekClient();

    private final Map<UUID, Long> chatCooldown = new ConcurrentHashMap<>();
    private final Map<UUID, Long> interactionCooldown = new ConcurrentHashMap<>();
    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();
    private final AtomicInteger globalInFlight = new AtomicInteger();

    public ChatService(ChatPlatform platform) {
        this.platform = platform;
    }

    public boolean ask(UUID player, String rawInput) {
        final ConfigModel config = platform.config();
        if (!config.hasApiKey()) {
            reply(player, Msg.of(Messages.MSG_NO_KEY));
            return false;
        }
        if (rawInput == null || rawInput.isBlank()) {
            reply(player, Msg.of(Messages.COMMAND_HELP));
            return false;
        }
        if (!acquire(player, chatCooldown, config.cooldownMillis, config)) {
            return false;
        }

        String input = rawInput.strip();
        if (input.length() > config.maxInputChars) {
            input = input.substring(0, config.maxInputChars);
            reply(player, Msg.of(Messages.MSG_TRUNCATED, config.maxInputChars));
        }

        String extra = systemExtras(config, player, input);
        List<ApiModels.Message> messages = PromptBuilder.build(
                config, sessions.history(player), platform.playerName(player),
                platform.playerWorld(player), input, extra);
        sessions.append(player, "user", input, config.maxHistory);

        request(player, player, config, messages, input, null);
        return true;
    }

    /**
     * Talk to an entity the player right clicked. The entity prompt becomes the
     * system message; history is kept per player+entity pair.
     */
    public boolean askEntity(UUID player, EntityProfile entity, String promptTemplate) {
        return askEntity(player, entity, promptTemplate, null);
    }

    /** Same as {@link #askEntity(UUID, EntityProfile, String)} but with a typed message. */
    public boolean askEntity(UUID player, EntityProfile entity, String promptTemplate, String message) {
        final ConfigModel config = platform.config();
        if (!config.interactionEnabled || entity == null) {
            return false;
        }
        if (!config.hasApiKey()) {
            reply(player, Msg.of(Messages.MSG_NO_KEY));
            return false;
        }
        if (!acquire(player, interactionCooldown, config.interactionCooldownMillis, config)) {
            return false;
        }

        UUID key = entityKey(player, entity.uuid, entity.profession);
        String system = InteractionRegistry.render(promptTemplate, entity,
                platform.playerName(player), platform.playerWorld(player));
        if (entity.tameable && !entity.tamed) {
            system = system + "\n[驯服] 未驯服，没有主人；不要叫玩家主人。";
        } else if (entity.owner != null && !entity.owner.isBlank()) {
            system = system + (entity.playerIsOwner
                    ? "\n[主人] " + entity.owner + "（就是当前玩家）"
                    : "\n[主人] " + entity.owner + "（当前玩家不是主人，不要叫他主人）");
        }
        String held = platform.heldItemContext(player);
        if (held != null && !held.isBlank()) {
            system = system + "\n\n" + held;
        }
        String trade = platform.tradeContext(entity.uuid, message);
        if (trade != null && !trade.isBlank()) {
            system = system + "\n\n" + trade;
        }
        String action = message == null || message.isBlank()
                ? "[动作] " + platform.playerName(player) + " 右键点击了你，请用你的身份简短回应。"
                : message.strip();
        List<ApiModels.Message> messages = PromptBuilder.build(
                config, sessions.history(key), platform.playerName(player),
                platform.playerWorld(player), action, system);
        sessions.append(key, "user", action, config.maxHistory);

        request(key, player, config, messages, action, entity.uuid);
        return true;
    }

    private void request(UUID sessionKey, UUID player, ConfigModel config,
                         List<ApiModels.Message> messages, String input, UUID bubbleEntity) {
        platform.sendActionBar(player, Msg.of(Messages.MSG_THINKING));
        client.complete(config, messages).whenComplete((completion, error) ->
                platform.runOnServer(() -> finish(sessionKey, player, config, input, completion, error, bubbleEntity)));
    }

    private boolean acquire(UUID player, Map<UUID, Long> cooldowns, int cooldownMillis, ConfigModel config) {
        long now = System.currentTimeMillis();
        Long until = cooldowns.get(player);
        if (until != null && until > now) {
            long seconds = Math.max(1L, (until - now + 999L) / 1000L);
            reply(player, Msg.of(Messages.MSG_COOLDOWN, seconds));
            return false;
        }
        if (!inFlight.add(player)) {
            reply(player, Msg.of(Messages.MSG_BUSY));
            return false;
        }
        if (config.maxConcurrentRequests > 0 && globalInFlight.incrementAndGet() > config.maxConcurrentRequests) {
            globalInFlight.decrementAndGet();
            inFlight.remove(player);
            reply(player, Msg.of(Messages.MSG_TOO_MANY));
            return false;
        }
        cooldowns.put(player, now + Math.max(0, cooldownMillis));
        return true;
    }

    private void finish(UUID sessionKey, UUID player, ConfigModel config,
                        String input,
                        ApiModels.Completion completion,
                        Throwable error,
                        UUID bubbleEntity) {
        inFlight.remove(player);
        if (config.maxConcurrentRequests > 0) {
            globalInFlight.decrementAndGet();
        }
        platform.sendActionBar(player, Msg.literal(""));

        if (error != null) {
            reply(player, Errors.friendly(error));
            return;
        }
        String answer = completion == null ? null : completion.firstContent();
        if (answer == null || answer.isBlank()) {
            reply(player, Msg.of(Messages.MSG_EMPTY_REPLY));
            return;
        }
        answer = answer.strip();

        CommandDirectives.Result directives = config.allowCommands
                ? CommandDirectives.extract(answer, config.commandWhitelist, config.maxCommandsPerReply)
                : null;
        String visible = directives == null ? answer : directives.text;
        sessions.append(sessionKey, "assistant", visible, config.maxHistory);

        if (!visible.isBlank()) {
            List<String> parts = ReplyChunker.chunk(visible, 200, config.maxReplyParts);
            for (String part : parts) {
                if (bubbleEntity != null) {
                    platform.sendAs(player, bubbleEntity, Msg.literal(part));
                } else if (config.broadcastToAll) {
                    platform.broadcast(Msg.literal(part));
                } else {
                    platform.send(player, Msg.literal(part));
                }
            }
        }

        if (directives != null && !directives.commands.isEmpty()) {
            int level = Math.min(config.commandPermissionLevel, platform.permissionLevel(player));
            int executed = 0;
            int failed = 0;
            for (String command : directives.commands) {
                if (platform.runCommand(player, command, level)) {
                    executed++;
                    if (config.logRequests) {
                        platform.log("executed command for " + platform.playerName(player) + ": /" + command);
                    }
                } else {
                    failed++;
                }
            }
            if (executed > 0) {
                reply(player, Msg.of(Messages.MSG_COMMANDS_EXECUTED, executed));
            }
            if (failed > 0) {
                reply(player, Msg.of(Messages.MSG_COMMANDS_FAILED, failed));
            }
        }
        if (directives != null && !directives.rejected.isEmpty()) {
            reply(player, Msg.of(Messages.MSG_COMMANDS_BLOCKED, directives.rejected.size()));
        }

        if (bubbleEntity != null && config.bubbleEnabled && !visible.isBlank()) {
            int argb = Colors.parseArgb(config.bubbleBackgroundColor, 0xCC101010);
            platform.showBubble(bubbleEntity, visible, config.bubbleDurationSeconds * 1000, argb);
        }
        if (config.logRequests) {
            platform.log("DeepSeek answered " + platform.playerName(player)
                    + " (in " + input.length() + " chars, out " + answer.length() + " chars)");
        }
    }

    private String positionNote(UUID player) {
        return "[位置] 维度=" + platform.playerWorld(player) + " " + platform.playerPosition(player);
    }

    private String systemExtras(ConfigModel config, UUID player, String input) {
        StringBuilder sb = new StringBuilder();
        if (config.sharePosition) {
            sb.append(positionNote(player));
        }
        String held = platform.heldItemContext(player);
        if (held != null && !held.isBlank()) {
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append(held);
            int count = materialCount(input);
            if (count > 0) {
                List<String> report = platform.recipeLines(player, count);
                if (!report.isEmpty()) {
                    sb.append("\n\n").append(String.join("\n", report));
                }
            }
        }
        if (config.allowCommands) {
            if (sb.length() > 0) {
                sb.append("\n\n");
            }
            sb.append(CommandDirectives.protocol(config.commandWhitelist));
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private volatile boolean undercoverEnabled;

    public void setUndercoverEnabled(boolean enabled) {
        this.undercoverEnabled = enabled;
    }

    public boolean isUndercoverEnabled() {
        return undercoverEnabled;
    }

    /** Sends one word to every selected player, with one random undercover. */
    public boolean undercover(UUID host, List<UUID> targets) {
        final ConfigModel config = platform.config();
        if (!undercoverEnabled) {
            reply(host, Msg.literal("谁是卧底未启用：先执行 /d undercover on"));
            return false;
        }
        if (targets == null || targets.size() < 2) {
            reply(host, Msg.literal("至少选择 2 名玩家：/d undercover <玩家...>"));
            return false;
        }
        if (!config.hasApiKey()) {
            String[][] pairs = {{"可乐", "雪碧"}, {"牛奶", "豆浆"}, {"包子", "饺子"}, {"医生", "护士"}};
            String[] pair = pairs[java.util.concurrent.ThreadLocalRandom.current().nextInt(pairs.length)];
            finishUndercover(host, targets, pair[0], pair[1]);
            return true;
        }
        List<ApiModels.Message> messages = new ArrayList<>();
        messages.add(ApiModels.Message.system(
                "你是派对游戏主持人。生成一对中文词语用于“谁是卧底”：平民词和卧底词相近但不同。只输出一行，格式：平民词|卧底词"));
        messages.add(ApiModels.Message.user("生成一对词语"));
        platform.send(host, Msg.literal("正在生成词语..."));
        client.complete(config, messages).whenComplete((completion, error) -> platform.runOnServer(() -> {
            if (error != null) {
                reply(host, Errors.friendly(error));
                return;
            }
            String raw = completion == null ? "" : completion.firstContent();
            String[] parts = raw == null ? new String[0] : raw.strip().split("[|｜]", 2);
            if (parts.length < 2 || parts[0].isBlank() || parts[1].isBlank()) {
                reply(host, Msg.literal("生成词语失败：" + raw));
                return;
            }
            finishUndercover(host, targets, parts[0].strip(), parts[1].strip());
        }));
        return true;
    }

    private void finishUndercover(UUID host, List<UUID> targets, String civilian, String undercoverWord) {
        List<UUID> shuffled = new ArrayList<>(targets);
        Collections.shuffle(shuffled);
        UUID spy = shuffled.get(0);
        for (UUID id : shuffled) {
            platform.showTitle(id, id.equals(spy) ? undercoverWord : civilian);
        }
        reply(host, Msg.literal("词语已发送。卧底：" + platform.playerName(spy)
                + "；平民词：" + civilian + "，卧底词：" + undercoverWord));
    }

    private static final Pattern CRAFT_COUNT = Pattern.compile(
            "(?:做|合成|需要|要|craft|make|need)\\s*(\\d{1,4})");
    private static final Pattern ITEM_COUNT = Pattern.compile("(\\d{1,4})\\s*个");

    /** Reads "\u505a64\u4e2a" style counts out of the player message. */
    private static int materialCount(String input) {
        if (input == null || input.isBlank()) {
            return 0;
        }
        String text = input.toLowerCase(Locale.ROOT);
        Matcher matcher = CRAFT_COUNT.matcher(text);
        if (!matcher.find()) {
            matcher = ITEM_COUNT.matcher(text);
            if (!matcher.find()) {
                return 0;
            }
        }
        try {
            return Math.max(0, Math.min(9999, Integer.parseInt(matcher.group(1))));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Recipe/material lines for the held item, used by /d recipe. */
    public List<String> recipe(UUID player, int items) {
        return platform.recipeLines(player, items);
    }

    private static UUID entityKey(UUID player, UUID entity, String profession) {
        String suffix = profession == null ? "" : "#" + profession;
        return UUID.nameUUIDFromBytes((player + "|" + entity + suffix).getBytes(StandardCharsets.UTF_8));
    }

    private void reply(UUID player, Msg msg) {
        platform.send(player, msg);
    }

    public void clear(UUID player) {
        sessions.clear(player);
        reply(player, Msg.of(Messages.MSG_CLEARED));
    }

    public Msg status(UUID player) {
        ConfigModel config = platform.config();
        return Msg.of(Messages.MSG_STATUS, config.model, config.baseUrl, config.maskedApiKey(),
                sessions.size(player), config.timeoutSeconds, config.broadcastToAll ? "on" : "off");
    }

    public static Msg help() {
        return Msg.of(Messages.COMMAND_HELP);
    }

    public void shutdown() {
        inFlight.clear();
        globalInFlight.set(0);
        chatCooldown.clear();
        interactionCooldown.clear();
    }
}