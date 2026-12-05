package chat.deepseek.core;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeepSeekClientTest {

    private HttpServer server;

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String start(int status, String body, long delayMillis) throws IOException {
        return start(status, body, delayMillis, 1);
    }

    /** Starts a server that answers with the given status/body, optionally only the first N calls. */
    private String start(int status, String body, long delayMillis, int repeat) throws IOException {
        AtomicInteger calls = new AtomicInteger();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/chat/completions", exchange -> {
            int call = calls.incrementAndGet();
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
            }
            int effective = call <= repeat ? status : 200;
            String effectiveBody = call <= repeat ? body
                    : "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"重试后成功\"}}]}";
            byte[] bytes = effectiveBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(effective, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private ConfigModel config(String baseUrl) {
        ConfigModel config = new ConfigModel();
        config.apiKey = "sk-test";
        config.baseUrl = baseUrl;
        config.timeoutSeconds = 5;
        return config;
    }

    @Test
    void successfulAnswerIsParsed() throws Exception {
        String baseUrl = start(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"你好，旅行者\"}}],"
                        + "\"usage\":{\"total_tokens\":12}}", 0);
        ApiModels.Completion completion = new DeepSeekClient()
                .complete(config(baseUrl), List.of(ApiModels.Message.user("hi")))
                .get();
        assertEquals("你好，旅行者", completion.firstContent());
        assertEquals(12, completion.usage.totalTokens);
    }

    @Test
    void invalidKeyProducesFriendlyMessage() throws Exception {
        String baseUrl = start(401, "{\"error\":{\"message\":\"Authentication Fails\",\"type\":\"authentication_error\"}}", 0);
        ExecutionException thrown = assertThrows(ExecutionException.class, () ->
                new DeepSeekClient().complete(config(baseUrl), List.of(ApiModels.Message.user("hi"))).get());
        Msg friendlyMsg = Errors.friendly(thrown);
        String friendly = Messages.fallback("zh_cn", friendlyMsg.key, friendlyMsg.args);
        assertTrue(friendly.contains("密钥无效"), friendly);
    }

    @Test
    void rateLimitIsRetriedOnce() throws Exception {
        String baseUrl = start(429, "{\"error\":{\"message\":\"rate limited\"}}", 0, 1);
        ApiModels.Completion completion = new DeepSeekClient()
                .complete(config(baseUrl), List.of(ApiModels.Message.user("hi")))
                .get(15, java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("重试后成功", completion.firstContent());
    }

    @Test
    void timeoutIsReportedAsTimeout() throws Exception {
        String baseUrl = start(200,
                "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"slow\"}}]}", 2500);
        ConfigModel config = config(baseUrl);
        config.timeoutSeconds = 1;
        DeepSeekClient client = new DeepSeekClient(Runnable::run);
        ExecutionException thrown = assertThrows(ExecutionException.class, () ->
                client.complete(config, List.of(ApiModels.Message.user("hi"))).get(20, java.util.concurrent.TimeUnit.SECONDS));
        Msg friendlyMsg = Errors.friendly(thrown);
        String friendly = Messages.fallback("zh_cn", friendlyMsg.key, friendlyMsg.args);
        assertTrue(friendly.contains("超时") || friendly.contains("网络"), friendly);
    }

    @Test
    void missingKeyFailsFast() {
        ConfigModel config = new ConfigModel();
        ExecutionException thrown = assertThrows(ExecutionException.class, () ->
                new DeepSeekClient().complete(config, List.of(ApiModels.Message.user("hi"))).get());
        Msg missingKeyMsg = Errors.friendly(thrown);
        assertTrue(Messages.fallback("zh_cn", missingKeyMsg.key, missingKeyMsg.args).contains("尚未配置"));
    }
}