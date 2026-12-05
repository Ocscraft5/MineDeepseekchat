package chat.deepseek.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * Non blocking client for any OpenAI compatible /chat/completions endpoint.
 *
 * <p>Every method returns a future; nothing here blocks the calling (server) thread.
 * A single retry is attempted for HTTP 429, HTTP 5xx and network failures.</p>
 */
public final class DeepSeekClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final long RETRY_DELAY_MILLIS = 500L;

    private final Gson gson = new GsonBuilder().disableHtmlEscaping().create();
    private final HttpClient directClient;
    private final Map<String, HttpClient> proxyClients = new ConcurrentHashMap<>();
    private final Executor retryExecutor;

    public DeepSeekClient() {
        this(CompletableFuture.delayedExecutor(RETRY_DELAY_MILLIS, TimeUnit.MILLISECONDS));
    }

    public DeepSeekClient(Executor retryExecutor) {
        this.directClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.retryExecutor = retryExecutor;
    }

    public CompletableFuture<ApiModels.Completion> complete(ConfigModel config, List<ApiModels.Message> messages) {
        if (config == null || !config.hasApiKey()) {
            return CompletableFuture.failedFuture(new ApiException(0, "no_key", "尚未配置 API 密钥"));
        }
        final String payload;
        try {
            payload = gson.toJson(buildRequest(config, messages));
        } catch (RuntimeException e) {
            return CompletableFuture.failedFuture(e);
        }
        return attempt(config, payload, 0);
    }

    private ApiModels.ChatRequest buildRequest(ConfigModel config, List<ApiModels.Message> messages) {
        ApiModels.ChatRequest request = new ApiModels.ChatRequest();
        request.model = config.model;
        request.messages = messages;
        request.temperature = config.temperature;
        request.maxTokens = config.maxTokens;
        request.stream = false;
        return request;
    }

    /** Reuses one client per proxy setting; rebuilt when the config changes. */
    private HttpClient clientFor(ConfigModel config) {
        if (!config.hasProxy()) {
            return directClient;
        }
        String host = config.proxyHost.trim();
        int port = config.proxyPort;
        String key = host + ":" + port;
        return proxyClients.computeIfAbsent(key, ignored -> HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .proxy(ProxySelector.of(new InetSocketAddress(host, port)))
                .build());
    }

    private CompletableFuture<ApiModels.Completion> attempt(ConfigModel config, String payload, int retry) {
        final HttpRequest request;
        try {
            request = HttpRequest.newBuilder(endpoint(config))
                    .timeout(Duration.ofSeconds(config.timeoutSeconds))
                    .header("Authorization", "Bearer " + config.apiKey.trim())
                    .header("Content-Type", "application/json; charset=utf-8")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                    .build();
        } catch (URISyntaxException | IllegalArgumentException e) {
            return CompletableFuture.failedFuture(new ApiException(0, "bad_url", "baseUrl 不合法：" + config.baseUrl, e));
        }

        return clientFor(config).sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .handle((response, error) -> {
                    if (error != null) {
                        Throwable cause = Errors.unwrap(error);
                        if (retry == 0 && !(cause instanceof ApiException)) {
                            return afterDelay(() -> attempt(config, payload, 1));
                        }
                        return CompletableFuture.<ApiModels.Completion>failedFuture(
                                new ApiException(0, "network", "网络请求失败", cause));
                    }
                    int status = response.statusCode();
                    if (status >= 200 && status < 300) {
                        return CompletableFuture.completedFuture(parseCompletion(response.body()));
                    }
                    if (retry == 0 && (status == 429 || status >= 500)) {
                        return afterDelay(() -> attempt(config, payload, 1));
                    }
                    return CompletableFuture.<ApiModels.Completion>failedFuture(parseError(status, response.body()));
                })
                .thenCompose(future -> future);
    }

    private URI endpoint(ConfigModel config) throws URISyntaxException {
        String base = config.baseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return new URI(base + "/chat/completions");
    }

    private CompletableFuture<ApiModels.Completion> afterDelay(Supplier<CompletableFuture<ApiModels.Completion>> next) {
        return CompletableFuture.supplyAsync(() -> Boolean.TRUE, retryExecutor).thenCompose(ignored -> next.get());
    }

    private ApiModels.Completion parseCompletion(String body) {
        final ApiModels.Completion completion;
        try {
            completion = gson.fromJson(body, ApiModels.Completion.class);
        } catch (JsonSyntaxException e) {
            throw new ApiException(0, "bad_json", "无法解析 DeepSeek 返回的数据", e);
        }
        if (completion == null || completion.firstContent() == null) {
            throw new ApiException(0, "empty", "DeepSeek 返回了空回复");
        }
        return completion;
    }

    private ApiException parseError(int status, String body) {
        String message = null;
        String type = "http_" + status;
        try {
            ApiModels.ApiErrorResponse parsed = gson.fromJson(body, ApiModels.ApiErrorResponse.class);
            if (parsed != null && parsed.error != null) {
                message = parsed.error.message;
                if (parsed.error.type != null) {
                    type = parsed.error.type;
                }
            }
        } catch (JsonSyntaxException ignored) {
            // fall through to the raw body below
        }
        if (message == null || message.isBlank()) {
            message = body == null ? "" : body.strip();
            if (message.length() > 200) {
                message = message.substring(0, 200) + "...";
            }
        }
        return new ApiException(status, type, message.isEmpty() ? ("HTTP " + status) : message);
    }
}
