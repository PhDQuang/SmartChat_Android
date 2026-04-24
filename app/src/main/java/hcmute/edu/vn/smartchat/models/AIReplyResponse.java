package hcmute.edu.vn.smartchat.models;

import java.util.List;

public class AIReplyResponse {
    private List<String> suggestions;

    public AIReplyResponse(List<String> suggestions) {
        this.suggestions = suggestions;
    }

    public List<String> getSuggestions() {
        return suggestions;
    }
}
