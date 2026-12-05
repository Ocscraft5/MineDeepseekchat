package chat.deepseek.core;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatServiceTest {

    private HttpServer server;

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String startServer(int status, String body) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static String text(Msg msg) {
        return msg.isLiteral() ? String.valueOf(msg.args[0]) : Messages.fallback("zh_cn", msg.key, msg.args);
    }

    private static final class RecordingPlatform implements ChatPlatform {
        final List<Msg> sent = new CopyOnWriteArrayList<>();
        final List<Msg> actionBar = new CopyOnWriteArrayList<>();
        final List<Msg> broadcast = new CopyOnWriteArrayList<>();
        final List<String> log = new CopyOnWriteArrayList<>();
        final List<String> commands = new CopyOnWriteArrayList<>();
        final List<String> bubbles = new CopyOnWriteArrayList<>();
        ConfigModel config = new ConfigModel();

        @Override public void send(UUID player, Msg msg) { sent.add(msg); }
        @Override public void sendActionBar(UUID player, Msg msg) { actionBar.add(msg); }
        @Override public void broadcast(Msg msg) { broadcast.add(msg); }
        @Override public boolean isOnline(UUID player) { return true; }
        @Override public String playerName(UUID player) { return "Steve"; }
        @Override public String playerWorld(UUID player) { return "minecraft:overworld"; }
        @Override public String playerPosition(UUID player) { return "10 64 -5"; }
        @Override public void runOnServer(Runnable task) { task.run(); }
        @Override public boolean runCommand(UUID player, String command, int permissionLevel) { commands.add(command); return true; }
        @Override public int permissionLevel(UUID player) { return 4; }
        @Override public void showBubble(UUID entityId, String text, int durationMillis, int argb) { bubbles.add(text); }
        @Override public ConfigModel config() { return config; }
        @Override public void log(String message) { log.add(message); }
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 10_000L;
        while (System.currentTimeMillis() < deadline) {
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(25L);
        }
    }

    @Test
    void missingKeyIsReportedWithoutCallingTheApi() {
        RecordingPlatform platform = new RecordingPlatform();
        ChatService service = new ChatService(platform);
        service.ask(UUID.randomUUID(), "hi");
        assertTrue(text(platform.sent.get(0)).contains("尚未配置"), text(platform.sent.get(0)));
    }

    @Test
    void answerIsSplitAndSentToTheAskingPlayer() throws Exception {
        String baseUrl = startServer(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"你好，旅行者\"}}]}");
        RecordingPlatform platform = new RecordingPlatform();
        platform.config.apiKey = "sk-test";
        platform.config.baseUrl = baseUrl;
        platform.config.maxHistory = 4;

        ChatService service = new ChatService(platform);
        service.ask(UUID.randomUUID(), "你好");

        await(() -> !platform.sent.isEmpty());
        assertTrue(text(platform.sent.get(0)).contains("你好，旅行者"), text(platform.sent.get(0)));
        assertTrue(platform.broadcast.isEmpty(), "default must not broadcast");
    }

    @Test
    void broadcastConfigSendsToEveryone() throws Exception {
        String baseUrl = startServer(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"全服都能看到\"}}]}");
        RecordingPlatform platform = new RecordingPlatform();
        platform.config.apiKey = "sk-test";
        platform.config.baseUrl = baseUrl;
        platform.config.broadcastToAll = true;

        ChatService service = new ChatService(platform);
        service.ask(UUID.randomUUID(), "hi");

        await(() -> !platform.broadcast.isEmpty());
        assertTrue(text(platform.broadcast.get(0)).contains("全服都能看到"), text(platform.broadcast.get(0)));
    }

    @Test
    void invalidKeyIsTurnedIntoAReadableMessage() throws Exception {
        String baseUrl = startServer(401, "{\"error\":{\"message\":\"Authentication Fails\"}}");
        RecordingPlatform platform = new RecordingPlatform();
        platform.config.apiKey = "sk-bad";
        platform.config.baseUrl = baseUrl;

        ChatService service = new ChatService(platform);
        service.ask(UUID.randomUUID(), "hi");

        await(() -> !platform.sent.isEmpty());
        assertTrue(text(platform.sent.get(0)).contains("密钥无效"), text(platform.sent.get(0)));
    }

    @Test
    void secondRequestIsRejectedWhileTheFirstIsRunning() throws Exception {
        String baseUrl = startServer(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"ok\"}}]}");
        RecordingPlatform platform = new RecordingPlatform();
        platform.config.apiKey = "sk-test";
        platform.config.baseUrl = baseUrl;
        platform.config.cooldownMillis = 5000;

        ChatService service = new ChatService(platform);
        UUID player = UUID.randomUUID();
        service.ask(player, "first");
        service.ask(player, "second");

        await(() -> platform.sent.size() >= 2);
        assertTrue(platform.sent.stream().anyMatch(m -> text(m).contains("请稍等")),
                platform.sent.stream().map(ChatServiceTest::text).toList().toString());
        assertTrue(platform.sent.stream().anyMatch(m -> text(m).contains("ok")),
                platform.sent.stream().map(ChatServiceTest::text).toList().toString());
    }

    @Test
    void commandBlockIsExecutedAndHidden() throws Exception {
        String baseUrl = startServer(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"好的\\n\u0060\u0060\u0060mc:command\\n/time set day\\n\u0060\u0060\u0060\"}}]}");
        RecordingPlatform platform = new RecordingPlatform();
        platform.config.apiKey = "sk-test";
        platform.config.baseUrl = baseUrl;
        platform.config.allowCommands = true;
        platform.config.commandWhitelist = List.of("time");
        platform.config.maxCommandsPerReply = 2;

        ChatService service = new ChatService(platform);
        service.ask(UUID.randomUUID(), "把时间设为白天");

        await(() -> !platform.commands.isEmpty());
        assertTrue(platform.commands.contains("time set day"), platform.commands.toString());
        assertTrue(platform.sent.stream().noneMatch(m -> text(m).contains("mc:command")),
                platform.sent.stream().map(ChatServiceTest::text).toList().toString());
        assertTrue(platform.sent.stream().anyMatch(m -> text(m).contains("已执行")),
                platform.sent.stream().map(ChatServiceTest::text).toList().toString());
    }

    @Test
    void clearResetsHistory() {
        RecordingPlatform platform = new RecordingPlatform();
        ChatService service = new ChatService(platform);
        service.clear(UUID.randomUUID());
        assertTrue(text(platform.sent.get(0)).contains("已清空"), text(platform.sent.get(0)));
    }
}