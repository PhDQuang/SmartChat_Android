package com.example.smartchat.network;

import java.util.List;

public class GeminiResponse {
    private List<Candidate> candidates;

    public List<Candidate> getCandidates() {
        return candidates;
    }

    public static class Candidate {
        private Content content;
        public Content getContent() { return content; }
    }

    public static class Content {
        private List<Part> parts;
        public List<Part> getParts() { return parts; }
    }

    public static class Part {
        private String text;
        public String getText() { return text; }
    }

    // Helper to get first text quickly (used in older repository)
    public String getFirstText() {
        if (candidates != null && !candidates.isEmpty()) {
            Content c = candidates.get(0).getContent();
            if (c != null && c.getParts() != null && !c.getParts().isEmpty()) {
                return c.getParts().get(0).getText();
            }
        }
        return "";
    }
}
