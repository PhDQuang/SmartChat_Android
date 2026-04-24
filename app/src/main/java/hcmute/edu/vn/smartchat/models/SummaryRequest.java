package hcmute.edu.vn.smartchat.models;

import java.util.List;

public class SummaryRequest {
    private List<Message> messages;

    public SummaryRequest(List<Message> messages) {
        this.messages = messages;
    }

    public List<Message> getMessages() {
        return messages;
    }
}
