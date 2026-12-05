package chat.deepseek.core;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/** DTOs for the OpenAI compatible /chat/completions endpoint. */
public final class ApiModels {

    private ApiModels() {
    }

    public static final class Message {
        public String role;
        public String content;

        public Message() {
        }

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }

        public static Message system(String content) {
            return new Message("system", content);
        }

        public static Message user(String content) {
            return new Message("user", content);
        }

        public static Message assistant(String content) {
            return new Message("assistant", content);
        }
    }

    public static final class ChatRequest {
        public String model;
        public List<Message> messages = Collections.emptyList();
        public double temperature = 1.0D;
        @SerializedName("max_tokens")
        public int maxTokens = 1024;
        public boolean stream = false;
        public String user;
    }

    public static final class Completion {
        public List<Choice> choices;
        public Usage usage;

        public String firstContent() {
            if (choices == null || choices.isEmpty()) {
                return null;
            }
            Choice choice = choices.get(0);
            return choice == null || choice.message == null ? null : choice.message.content;
        }
    }

    public static final class Choice {
        public Message message;
        @SerializedName("finish_reason")
        public String finishReason;
    }

    public static final class Usage {
        @SerializedName("prompt_tokens")
        public int promptTokens;
        @SerializedName("completion_tokens")
        public int completionTokens;
        @SerializedName("total_tokens")
        public int totalTokens;
    }

    public static final class ApiErrorResponse {
        public ApiError error;
    }

    public static final class ApiError {
        public String message;
        public String type;
        public String code;
    }
}
