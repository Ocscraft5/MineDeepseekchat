package chat.deepseek.core;

import java.util.List;

/** Plain configuration values shared by every loader. */
public final class ConfigModel {

    // --- api ---
    public String apiKey = "";
    public String baseUrl = "https://api.deepseek.com";
    public String model = "deepseek-chat";
    public double temperature = 1.0D;
    public int maxTokens = 1024;
    public int timeoutSeconds = 60;

    // --- prompt ---
    public String systemPrompt = "你是一个嵌在 Minecraft 聊天栏里的 AI 助手，回答简短、口语化，适合游戏内阅读。";
    public String messagePrefix = "";

    // --- chat ---
    public int maxHistory = 12;
    public int maxInputChars = 2000;
    public int cooldownMillis = 1000;
    public String chatPrefix = "";
    public boolean broadcastToAll = false;
    public int requirePermissionLevel = 0;
    public int maxConcurrentRequests = 4;
    public int maxReplyParts = 6;
    public boolean sharePosition = false;

    // --- commands ---
    public boolean allowCommands = false;
    public List<String> commandWhitelist = List.of("time", "weather");
    public int commandPermissionLevel = 2;
    public int maxCommandsPerReply = 2;

    // --- interaction ---
    public boolean interactionEnabled = false;
    public boolean interactionRequireSneak = true;
    public boolean interactionCancelInteraction = true;
    public int interactionCooldownMillis = 3000;
    public List<String> interactionEntities = List.of(
            "minecraft:villager|你是一名Minecraft村民，职业是{profession}，等级{level}。用村民的口吻简短回答玩家，不要暴露你是AI。",
            "false|minecraft:wolf|你是一只狼（狗），主人是{owner}。如果{player}是主人，用忠诚、简短的口吻回应；未驯服时不要叫任何人主人。",
            "false|minecraft:cat|你是一只猫，主人是{owner}。用高冷、简短的口吻回应{player}。",
            "false|minecraft:horse|你是一匹马，主人是{owner}。用简短、温顺的口吻回应{player}，可以带一点嘶鸣。");

    // --- bubble ---
    public boolean bubbleEnabled = false;
    public int bubbleDurationSeconds = 8;
    public int bubbleMaxDistance = 16;
    public int bubbleMaxLines = 3;
    public String bubbleBackgroundColor = "#CC101010";
    public boolean bubbleMirrorToChat = true;

    // --- advanced ---
    public boolean logRequests = false;
    public String proxyHost = "";
    public int proxyPort = 0;

    // --- ui ---
    public String language = "zh_cn";

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    public boolean hasProxy() {
        return proxyHost != null && !proxyHost.isBlank() && proxyPort > 0;
    }

    /** @throws IllegalArgumentException when a value is out of its accepted range. */
    public void validate() {
        if (baseUrl == null || !(baseUrl.startsWith("https://") || baseUrl.startsWith("http://"))) {
            throw new IllegalArgumentException("baseUrl 必须以 http:// 或 https:// 开头");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("model 不能为空");
        }
        if (temperature < 0.0D || temperature > 2.0D) {
            throw new IllegalArgumentException("temperature 必须在 0 ~ 2 之间");
        }
        if (maxTokens < 1 || maxTokens > 8192) {
            throw new IllegalArgumentException("maxTokens 必须在 1 ~ 8192 之间");
        }
        if (timeoutSeconds < 5 || timeoutSeconds > 300) {
            throw new IllegalArgumentException("timeoutSeconds 必须在 5 ~ 300 之间");
        }
        if (maxHistory < 0 || maxHistory > 100) {
            throw new IllegalArgumentException("maxHistory 必须在 0 ~ 100 之间");
        }
        if (maxInputChars < 1 || maxInputChars > 8000) {
            throw new IllegalArgumentException("maxInputChars 必须在 1 ~ 8000 之间");
        }
        if (cooldownMillis < 0 || cooldownMillis > 60000) {
            throw new IllegalArgumentException("cooldownMillis 必须在 0 ~ 60000 之间");
        }
        if (proxyPort < 0 || proxyPort > 65535) {
            throw new IllegalArgumentException("proxyPort 必须在 0 ~ 65535 之间");
        }
        if (commandPermissionLevel < 0 || commandPermissionLevel > 4) {
            throw new IllegalArgumentException("commandPermissionLevel 必须在 0 ~ 4 之间");
        }
        if (maxCommandsPerReply < 0 || maxCommandsPerReply > 8) {
            throw new IllegalArgumentException("maxCommandsPerReply 必须在 0 ~ 8 之间");
        }
        if (bubbleDurationSeconds < 2 || bubbleDurationSeconds > 30) {
            throw new IllegalArgumentException("bubbleDurationSeconds 必须在 2 ~ 30 之间");
        }
        if (bubbleMaxDistance < 1 || bubbleMaxDistance > 64) {
            throw new IllegalArgumentException("bubbleMaxDistance 必须在 1 ~ 64 之间");
        }
        if (bubbleMaxLines < 1 || bubbleMaxLines > 5) {
            throw new IllegalArgumentException("bubbleMaxLines 必须在 1 ~ 5 之间");
        }
        if (!"zh_cn".equals(language) && !"en_us".equals(language)) {
            throw new IllegalArgumentException("language 只能是 zh_cn 或 en_us");
        }
    }

    /** Never log the whole key. */
    public String maskedApiKey() {
        if (!hasApiKey()) {
            return "<unset>";
        }
        String k = apiKey.trim();
        if (k.length() <= 4) {
            return "****";
        }
        return "****" + k.substring(k.length() - 4);
    }
}