package hcmute.edu.vn.smartchat.models;

public class ChatbotMessage {
    private String role;
    private String content;
    private long timestamp;

    public ChatbotMessage() {
    }

    public ChatbotMessage(String role, String content, long timestamp) {
        this.role = role;
        this.content = content;
        this.timestamp = timestamp;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public long getTimestamp() {
        return timestamp;
    }
}
