package hcmute.edu.vn.smartchat.network;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class OpenAiModels {
    public static class ChatCompletionRequest {
        @SerializedName("model")
        private final String model;
        @SerializedName("messages")
        private final List<ChatMessageBody> messages;
        @SerializedName("temperature")
        private final double temperature;

        public ChatCompletionRequest(String model, List<ChatMessageBody> messages, double temperature) {
            this.model = model;
            this.messages = messages;
            this.temperature = temperature;
        }
    }

    public static class ChatMessageBody {
        @SerializedName("role")
        private final String role;
        @SerializedName("content")
        private final String content;

        public ChatMessageBody(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    public static class ChatCompletionResponse {
        @SerializedName("choices")
        private List<Choice> choices = new ArrayList<>();

        public List<Choice> getChoices() {
            return choices;
        }
    }

    public static class Choice {
        @SerializedName("message")
        private MessageContent message;

        public MessageContent getMessage() {
            return message;
        }
    }

    public static class MessageContent {
        @SerializedName("content")
        private String content;

        public String getContent() {
            return content;
        }
    }
}
