package chat.deepseek.forge;

import chat.deepseek.core.ConfigModel;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** ForgeConfigSpec mirror of {@link ConfigModel}. */
public final class ForgeConfig {

    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.ConfigValue<String> API_KEY;
    private static final ForgeConfigSpec.ConfigValue<String> BASE_URL;
    private static final ForgeConfigSpec.ConfigValue<String> MODEL;
    private static final ForgeConfigSpec.DoubleValue TEMPERATURE;
    private static final ForgeConfigSpec.IntValue MAX_TOKENS;
    private static final ForgeConfigSpec.IntValue TIMEOUT;
    private static final ForgeConfigSpec.ConfigValue<String> SYSTEM_PROMPT;
    private static final ForgeConfigSpec.ConfigValue<String> MESSAGE_PREFIX;
    private static final ForgeConfigSpec.IntValue MAX_HISTORY;
    private static final ForgeConfigSpec.IntValue MAX_INPUT;
    private static final ForgeConfigSpec.IntValue COOLDOWN;
    private static final ForgeConfigSpec.ConfigValue<String> CHAT_PREFIX;
    private static final ForgeConfigSpec.BooleanValue BROADCAST;
    private static final ForgeConfigSpec.IntValue PERMISSION;
    private static final ForgeConfigSpec.IntValue MAX_CONCURRENT;
    private static final ForgeConfigSpec.IntValue MAX_PARTS;
    private static final ForgeConfigSpec.BooleanValue SHARE_POSITION;
    private static final ForgeConfigSpec.BooleanValue ALLOW_COMMANDS;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> COMMAND_WHITELIST;
    private static final ForgeConfigSpec.IntValue COMMAND_PERMISSION;
    private static final ForgeConfigSpec.IntValue MAX_COMMANDS;
    private static final ForgeConfigSpec.BooleanValue INTERACTION_ENABLED;
    private static final ForgeConfigSpec.BooleanValue INTERACTION_SNEAK;
    private static final ForgeConfigSpec.BooleanValue INTERACTION_CANCEL;
    private static final ForgeConfigSpec.IntValue INTERACTION_COOLDOWN;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> INTERACTION_ENTITIES;
    private static final ForgeConfigSpec.BooleanValue BUBBLE_ENABLED;
    private static final ForgeConfigSpec.IntValue BUBBLE_DURATION;
    private static final ForgeConfigSpec.IntValue BUBBLE_DISTANCE;
    private static final ForgeConfigSpec.IntValue BUBBLE_LINES;
    private static final ForgeConfigSpec.ConfigValue<String> BUBBLE_BACKGROUND;
    private static final ForgeConfigSpec.BooleanValue BUBBLE_MIRROR;
    private static final ForgeConfigSpec.BooleanValue LOG_REQUESTS;
    private static final ForgeConfigSpec.ConfigValue<String> PROXY_HOST;
    private static final ForgeConfigSpec.IntValue PROXY_PORT;
    private static final ForgeConfigSpec.ConfigValue<String> LANGUAGE;

    private static volatile ConfigModel recent;
    private static volatile long recentAt;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("DeepSeek Chat - talk to an OpenAI compatible API from the chat bar").push("api");
        API_KEY = b.comment("API key. Never share this file.")
                .define("apiKey", "");
        BASE_URL = b.comment("Base URL of any OpenAI compatible endpoint")
                .define("baseUrl", "https://api.deepseek.com");
        MODEL = b.comment("Model name, e.g. deepseek-chat")
                .define("model", "deepseek-chat");
        TEMPERATURE = b.comment("Sampling temperature, 0 ~ 2")
                .defineInRange("temperature", 1.0D, 0.0D, 2.0D);
        MAX_TOKENS = b.comment("Maximum tokens per answer")
                .defineInRange("maxTokens", 1024, 1, 8192);
        TIMEOUT = b.comment("Request timeout in seconds")
                .defineInRange("timeoutSeconds", 60, 5, 300);
        b.pop();

        b.comment("Prompts").push("prompt");
        SYSTEM_PROMPT = b.comment("System prompt sent with every request")
                .define("systemPrompt", "你是一个嵌在 Minecraft 聊天栏里的 AI 助手，回答简短、口语化，适合游戏内阅读。");
        MESSAGE_PREFIX = b.comment("Prefix added to every user message; supports {player} {time} {world}")
                .define("messagePrefix", "");
        b.pop();

        b.comment("Chat behaviour").push("chat");
        MAX_HISTORY = b.comment("Number of history messages kept per player (more = more expensive)")
                .defineInRange("maxHistory", 12, 0, 100);
        MAX_INPUT = b.comment("Maximum characters accepted from the player")
                .defineInRange("maxInputChars", 2000, 1, 8000);
        COOLDOWN = b.comment("Per player cooldown in milliseconds")
                .defineInRange("cooldownMillis", 1000, 0, 60000);
        CHAT_PREFIX = b.comment("Chat interception prefix, e.g. \"!\". Empty = commands only")
                .define("chatPrefix", "");
        BROADCAST = b.comment("true = broadcast answers to everyone, false = only the asker")
                .define("broadcastToAll", false);
        PERMISSION = b.comment("Minimum permission level required to use the commands")
                .defineInRange("requirePermissionLevel", 0, 0, 4);
        MAX_CONCURRENT = b.comment("Global concurrent request limit, 0 = unlimited")
                .defineInRange("maxConcurrentRequests", 4, 0, 64);
        MAX_PARTS = b.comment("Maximum chat messages one answer is split into")
                .defineInRange("maxReplyParts", 6, 1, 20);
        SHARE_POSITION = b.comment("Send the player position and dimension with each request")
                .define("sharePosition", false);
        b.pop();

        b.comment("Let the model run commands").push("commands");
        ALLOW_COMMANDS = b.comment("Allow the model to run the commands listed below")
                .define("allowCommands", false);
        COMMAND_WHITELIST = b.comment("Allowed command roots (first word). Empty = block everything")
                .defineList("commandWhitelist", List.of("time", "weather"), o -> o instanceof String);
        COMMAND_PERMISSION = b.comment("Permission level used when running model commands (capped by the player's own level)")
                .defineInRange("commandPermissionLevel", 2, 0, 4);
        MAX_COMMANDS = b.comment("Maximum commands executed per answer")
                .defineInRange("maxCommandsPerReply", 2, 0, 8);
        b.pop();

        b.comment("Right click entity interaction").push("interaction");
        INTERACTION_ENABLED = b.comment("Enable talking to configured entities")
                .define("enabled", false);
        INTERACTION_SNEAK = b.comment("Require sneaking, so normal interactions keep working")
                .define("requireSneak", true);
        INTERACTION_CANCEL = b.comment("Cancel the vanilla interaction (e.g. villager trading) when the AI replies")
                .define("cancelInteraction", true);
        INTERACTION_COOLDOWN = b.comment("Per player interaction cooldown in milliseconds")
                .defineInRange("cooldownMillis", 3000, 0, 60000);
        INTERACTION_ENTITIES = b.comment("Entries: entityId|prompt (separate with ;). Placeholders: {profession} {level} {name} {health} {player} {world}")
                .defineList("entities", List.of(
                        "minecraft:villager|你是一名Minecraft村民，职业是{profession}，等级{level}。用村民的口吻简短回答玩家，不要暴露你是AI。",
                        "false|minecraft:wolf|你是一只狼（狗），主人是{owner}。如果{player}是主人，用忠诚、简短的口吻回应；未驯服时不要叫任何人主人。",
                        "false|minecraft:cat|你是一只猫，主人是{owner}。用高冷、简短的口吻回应{player}。",
                        "false|minecraft:horse|你是一匹马，主人是{owner}。用简短、温顺的口吻回应{player}，可以带一点嘶鸣。"),
                        o -> o instanceof String);
        b.pop();

        b.comment("Speech bubbles above entities (requires the mod on the client)").push("bubble");
        BUBBLE_ENABLED = b.comment("Enable speech bubbles").define("enabled", false);
        BUBBLE_DURATION = b.comment("How long a bubble stays visible").defineInRange("durationSeconds", 8, 2, 30);
        BUBBLE_DISTANCE = b.comment("Only players within this distance receive the bubble").defineInRange("maxDistance", 16, 1, 64);
        BUBBLE_LINES = b.comment("Maximum lines per bubble").defineInRange("maxLines", 3, 1, 5);
        BUBBLE_BACKGROUND = b.comment("Background colour as #AARRGGBB").define("backgroundColor", "#CC101010");
        BUBBLE_MIRROR = b.comment("Also send the answer to the chat bar").define("mirrorToChat", true);
        b.pop();

        b.comment("Advanced").push("advanced");
        LOG_REQUESTS = b.comment("Log request sizes and timings (never the key or the content)")
                .define("logRequests", false);
        PROXY_HOST = b.comment("HTTP proxy host for the API call. Java ignores the system proxy by default")
                .define("proxyHost", "");
        PROXY_PORT = b.comment("HTTP proxy port, 0 = direct connection")
                .defineInRange("proxyPort", 0, 0, 65535);
        b.pop();

        b.comment("User interface").push("ui");
        LANGUAGE = b.comment("Fallback language for clients without the mod: zh_cn or en_us")
                .define("language", "zh_cn");
        b.pop();

        SPEC = b.build();
    }

    private ForgeConfig() {
    }

    public static ConfigModel snapshot() {
        ConfigModel cached = recent;
        if (cached != null && System.currentTimeMillis() - recentAt < 5000L) {
            return cached;
        }
        ConfigModel c = new ConfigModel();
        c.apiKey = safe(API_KEY, "");
        c.baseUrl = safe(BASE_URL, c.baseUrl);
        c.model = safe(MODEL, c.model);
        c.temperature = safeDouble(TEMPERATURE, c.temperature);
        c.maxTokens = safeInt(MAX_TOKENS, c.maxTokens);
        c.timeoutSeconds = safeInt(TIMEOUT, c.timeoutSeconds);
        c.systemPrompt = safe(SYSTEM_PROMPT, c.systemPrompt);
        c.messagePrefix = safe(MESSAGE_PREFIX, "");
        c.maxHistory = safeInt(MAX_HISTORY, c.maxHistory);
        c.maxInputChars = safeInt(MAX_INPUT, c.maxInputChars);
        c.cooldownMillis = safeInt(COOLDOWN, c.cooldownMillis);
        c.chatPrefix = safe(CHAT_PREFIX, "");
        c.broadcastToAll = safeBool(BROADCAST, false);
        c.requirePermissionLevel = safeInt(PERMISSION, 0);
        c.maxConcurrentRequests = safeInt(MAX_CONCURRENT, 4);
        c.maxReplyParts = safeInt(MAX_PARTS, 6);
        c.sharePosition = safeBool(SHARE_POSITION, false);
        c.allowCommands = safeBool(ALLOW_COMMANDS, false);
        c.commandWhitelist = safeList(COMMAND_WHITELIST, c.commandWhitelist);
        c.commandPermissionLevel = safeInt(COMMAND_PERMISSION, 2);
        c.maxCommandsPerReply = safeInt(MAX_COMMANDS, 2);
        c.interactionEnabled = safeBool(INTERACTION_ENABLED, false);
        c.interactionRequireSneak = safeBool(INTERACTION_SNEAK, true);
        c.interactionCancelInteraction = safeBool(INTERACTION_CANCEL, true);
        c.interactionCooldownMillis = safeInt(INTERACTION_COOLDOWN, 3000);
        c.interactionEntities = safeList(INTERACTION_ENTITIES, c.interactionEntities);
        c.bubbleEnabled = safeBool(BUBBLE_ENABLED, false);
        c.bubbleDurationSeconds = safeInt(BUBBLE_DURATION, 8);
        c.bubbleMaxDistance = safeInt(BUBBLE_DISTANCE, 16);
        c.bubbleMaxLines = safeInt(BUBBLE_LINES, 3);
        c.bubbleBackgroundColor = safe(BUBBLE_BACKGROUND, "#CC101010");
        c.bubbleMirrorToChat = safeBool(BUBBLE_MIRROR, true);
        c.logRequests = safeBool(LOG_REQUESTS, false);
        c.proxyHost = safe(PROXY_HOST, "");
        c.proxyPort = safeInt(PROXY_PORT, 0);
        c.language = safe(LANGUAGE, "zh_cn");
        return c;
    }

    /** Writes every editable value back to the config file. */
    public static void save(ConfigModel c) {
        API_KEY.set(c.apiKey);
        BASE_URL.set(c.baseUrl);
        MODEL.set(c.model);
        TEMPERATURE.set(clamp(c.temperature, 0.0D, 2.0D));
        MAX_TOKENS.set(clamp(c.maxTokens, 1, 8192));
        TIMEOUT.set(clamp(c.timeoutSeconds, 5, 300));
        SYSTEM_PROMPT.set(c.systemPrompt);
        MESSAGE_PREFIX.set(c.messagePrefix);
        MAX_HISTORY.set(clamp(c.maxHistory, 0, 100));
        MAX_INPUT.set(clamp(c.maxInputChars, 1, 8000));
        COOLDOWN.set(clamp(c.cooldownMillis, 0, 60000));
        CHAT_PREFIX.set(c.chatPrefix);
        BROADCAST.set(c.broadcastToAll);
        PERMISSION.set(clamp(c.requirePermissionLevel, 0, 4));
        MAX_CONCURRENT.set(clamp(c.maxConcurrentRequests, 0, 64));
        MAX_PARTS.set(clamp(c.maxReplyParts, 1, 20));
        SHARE_POSITION.set(c.sharePosition);
        ALLOW_COMMANDS.set(c.allowCommands);
        COMMAND_WHITELIST.set(c.commandWhitelist == null ? List.of() : new ArrayList<>(c.commandWhitelist));
        COMMAND_PERMISSION.set(clamp(c.commandPermissionLevel, 0, 4));
        MAX_COMMANDS.set(clamp(c.maxCommandsPerReply, 0, 8));
        INTERACTION_ENABLED.set(c.interactionEnabled);
        INTERACTION_SNEAK.set(c.interactionRequireSneak);
        INTERACTION_CANCEL.set(c.interactionCancelInteraction);
        INTERACTION_COOLDOWN.set(clamp(c.interactionCooldownMillis, 0, 60000));
        INTERACTION_ENTITIES.set(c.interactionEntities == null ? List.of() : new ArrayList<>(c.interactionEntities));
        BUBBLE_ENABLED.set(c.bubbleEnabled);
        BUBBLE_DURATION.set(clamp(c.bubbleDurationSeconds, 2, 30));
        BUBBLE_DISTANCE.set(clamp(c.bubbleMaxDistance, 1, 64));
        BUBBLE_LINES.set(clamp(c.bubbleMaxLines, 1, 5));
        BUBBLE_BACKGROUND.set(c.bubbleBackgroundColor);
        BUBBLE_MIRROR.set(c.bubbleMirrorToChat);
        LOG_REQUESTS.set(c.logRequests);
        PROXY_HOST.set(c.proxyHost);
        PROXY_PORT.set(clamp(c.proxyPort, 0, 65535));
        LANGUAGE.set("en_us".equals(c.language) ? "en_us" : "zh_cn");
        SPEC.save();
        recent = c;
        recentAt = System.currentTimeMillis();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String safe(ForgeConfigSpec.ConfigValue<String> value, String fallback) {
        try {
            String v = value.get();
            return v == null ? fallback : v;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int safeInt(ForgeConfigSpec.IntValue value, int fallback) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static double safeDouble(ForgeConfigSpec.DoubleValue value, double fallback) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static boolean safeBool(ForgeConfigSpec.BooleanValue value, boolean fallback) {
        try {
            return value.get();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static List<String> safeList(ForgeConfigSpec.ConfigValue<List<? extends String>> value, List<String> fallback) {
        try {
            List<String> out = new ArrayList<>();
            for (Object o : value.get()) {
                if (o != null) {
                    out.add(String.valueOf(o));
                }
            }
            return out;
        } catch (RuntimeException e) {
            return fallback;
        }
    }
}