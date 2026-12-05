package chat.deepseek.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Translation keys with a built-in fallback in both languages. The client mod
 * ships the same keys in assets/deepseekchat/lang/*.json; a vanilla client sees
 * the fallback of the configured language.
 */
public final class Messages {

    public static final String COMMAND_HELP = "deepseekchat.command.help";
    public static final String COMMAND_ONLY_PLAYER = "deepseekchat.command.only_player";
    public static final String MSG_NO_KEY = "deepseekchat.msg.no_key";
    public static final String MSG_THINKING = "deepseekchat.msg.thinking";
    public static final String MSG_COOLDOWN = "deepseekchat.msg.cooldown";
    public static final String MSG_BUSY = "deepseekchat.msg.busy";
    public static final String MSG_TOO_MANY = "deepseekchat.msg.too_many";
    public static final String MSG_TRUNCATED = "deepseekchat.msg.truncated";
    public static final String MSG_CLEARED = "deepseekchat.msg.cleared";
    public static final String MSG_EMPTY_REPLY = "deepseekchat.msg.empty_reply";
    public static final String MSG_STATUS = "deepseekchat.msg.status";
    public static final String ERROR_AUTH = "deepseekchat.error.auth";
    public static final String ERROR_BALANCE = "deepseekchat.error.balance";
    public static final String ERROR_RATE = "deepseekchat.error.rate";
    public static final String ERROR_SERVER = "deepseekchat.error.server";
    public static final String ERROR_TIMEOUT = "deepseekchat.error.timeout";
    public static final String ERROR_NETWORK = "deepseekchat.error.network";
    public static final String ERROR_BAD_REQUEST = "deepseekchat.error.bad_request";
    public static final String ERROR_NOT_FOUND = "deepseekchat.error.not_found";
    public static final String ERROR_EMPTY = "deepseekchat.error.empty";
    public static final String ERROR_SSL = "deepseekchat.error.ssl";
    public static final String ERROR_GENERIC = "deepseekchat.error.generic";
    public static final String ERROR_COMMAND_FAILED = "deepseekchat.error.command_failed";
    public static final String MSG_COMMANDS_EXECUTED = "deepseekchat.msg.commands_executed";
    public static final String MSG_COMMANDS_BLOCKED = "deepseekchat.msg.commands_blocked";
    public static final String MSG_COMMANDS_FAILED = "deepseekchat.msg.commands_failed";

    private static final Map<String, String[]> TABLE = new HashMap<>();

    static {
        put(COMMAND_HELP,
                "用法：/deepseek <消息>  |  clear 清空历史  |  recipe [数量] 查看主手配方/材料  |  status 当前配置  |  help 帮助（别名：/d、/deepseekchat）",
                "Usage: /deepseek <message> | clear | recipe [count] | status | help (aliases: /d, /deepseekchat)");
        put(COMMAND_ONLY_PLAYER, "该命令只能由玩家执行", "This command can only be used by a player");
        put(MSG_NO_KEY,
                "尚未配置 API 密钥：请编辑 config/deepseekchat-common.toml 里的 apiKey",
                "No API key configured: set apiKey in config/deepseekchat-common.toml");
        put(MSG_THINKING, "DeepSeek 正在思考…", "DeepSeek is thinking...");
        put(MSG_COOLDOWN, "请稍等 %s 秒再提问", "Please wait %s s before asking again");
        put(MSG_BUSY, "上一条还在思考中，请稍候", "The previous question is still running");
        put(MSG_TOO_MANY, "服务器正在处理的 DeepSeek 请求过多，请稍后再试", "Too many DeepSeek requests are running, try again later");
        put(MSG_TRUNCATED, "输入过长，已截断到 %s 字符", "Input too long, truncated to %s characters");
        put(MSG_CLEARED, "已清空你的对话历史", "Chat history cleared");
        put(MSG_EMPTY_REPLY, "DeepSeek 返回了空回复", "DeepSeek returned an empty answer");
        put(MSG_STATUS, "模型=%s  地址=%s  密钥=%s  历史=%s 条  超时=%ss  广播=%s",
                "model=%s  url=%s  key=%s  history=%s  timeout=%ss  broadcast=%s");
        put(ERROR_AUTH, "API 密钥无效或没有权限，请检查 config 中的 apiKey", "Invalid API key or no permission");
        put(ERROR_BALANCE, "DeepSeek 账户余额不足", "DeepSeek account balance is insufficient");
        put(ERROR_RATE, "请求过于频繁，请稍后再试", "Rate limited, try again later");
        put(ERROR_SERVER, "DeepSeek 服务暂时不可用（HTTP %s），请稍后再试", "DeepSeek is unavailable (HTTP %s), try again later");
        put(ERROR_TIMEOUT, "请求 DeepSeek 超时，请稍后再试（可在 config 调大 timeoutSeconds）",
                "Request timed out (raise timeoutSeconds in the config)");
        put(ERROR_NETWORK, "无法连接 DeepSeek 服务器，请检查网络或代理设置", "Cannot reach DeepSeek, check network or proxy settings");
        put(ERROR_BAD_REQUEST, "请求参数有误：%s", "Bad request: %s");
        put(ERROR_NOT_FOUND, "接口地址不存在，请检查 baseUrl 与 model", "Endpoint not found, check baseUrl and model");
        put(ERROR_EMPTY, "DeepSeek 返回了空回复", "DeepSeek returned an empty answer");
        put(ERROR_SSL, "与 DeepSeek 建立安全连接失败，请检查系统时间或代理", "TLS handshake failed, check the clock or proxy");
        put(ERROR_GENERIC, "调用 DeepSeek 失败：%s", "DeepSeek call failed: %s");
        put(ERROR_COMMAND_FAILED, "命令执行失败：%s", "Command failed: %s");
        put(MSG_COMMANDS_EXECUTED, "已执行 %s 条指令", "Executed %s command(s)");
        put(MSG_COMMANDS_BLOCKED, "已阻止 %s 条指令（不在白名单或被硬性禁止）", "Blocked %s command(s) (not whitelisted or hard-blocked)");
        put(MSG_COMMANDS_FAILED, "%s 条指令执行失败（权限或语法）", "%s command(s) failed (permission or syntax)");
    }

    private static void put(String key, String zh, String en) {
        TABLE.put(key, new String[]{zh, en});
    }

    public static String fallback(String language, String key, Object... args) {
        String[] pair = TABLE.get(key);
        String pattern;
        if (pair == null) {
            pattern = key;
        } else {
            pattern = "en_us".equalsIgnoreCase(language) ? pair[1] : pair[0];
        }
        if (args == null || args.length == 0) {
            return pattern;
        }
        try {
            return String.format(pattern, args);
        } catch (RuntimeException e) {
            return pattern;
        }
    }

    public static boolean known(String key) {
        return TABLE.containsKey(key);
    }

    private Messages() {
    }
}