package hcmute.edu.vn.smartchat.models;

import java.util.List;

public class AIReplyRequest {
    private List<Message> recentMessages;
    private String tone;
    private String currentUserName;

    public AIReplyRequest(List<Message> recentMessages, String tone, String currentUserName) {
        this.recentMessages = recentMessages;
        this.tone = tone;
        this.currentUserName = currentUserName;
    }

    public List<Message> getRecentMessages() {
        return recentMessages;
    }

    public String getTone() {
        return tone;
    }

    public String getCurrentUserName() {
        return currentUserName;
    }
}
