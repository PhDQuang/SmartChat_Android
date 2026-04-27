package com.example.smartchat.network;

import java.util.ArrayList;
import java.util.List;

/**
 * Request body for Gemini API calls.
 * The API expects a list of "content" objects where each object has a "role" (user/assistant) and
 * a list of "parts" containing the text. We expose static factory methods for the three use‑cases
 * required by the app: smart‑reply, summarization and translation.
 */
public class GeminiRequest {
    public List<Content> contents = new ArrayList<>();
    public GenerationConfig generationConfig;
    
    public GeminiRequest() {}
    public GeminiRequest(List<Content> contents) { this.contents = contents; }

    public static class Content {
        public String role; // "user" or "assistant"
        public List<Part> parts = new ArrayList<>();
        public Content() {}
        public Content(String role, List<Part> parts) {
            this.role = role;
            this.parts = parts;
        }
    }

    public static class Part {
        public String text;
        public Part(String text) { this.text = text; }
    }

    public static class GenerationConfig {
        public double temperature = 0.7;
        public int maxOutputTokens = 512;
    }

    /**
     * Build a request for smart‑reply.
     * We send the last few messages (role = "user" for the current user, "assistant" for the other side).
     * The selectedStyle string is used to modify the prompt (e.g., "friendly", "formal").
     */
    public static GeminiRequest forSmartReply(List<com.example.smartchat.models.Message> recentMessages,
                                              String style) {
        GeminiRequest req = new GeminiRequest();
        // Build a simple prompt that includes the style instruction.
        StringBuilder prompt = new StringBuilder();
        prompt.append("Give a short reply in a ").append(style).append(" tone. Use the last messages as context.\n");
        for (com.example.smartchat.models.Message m : recentMessages) {
            String role = m.getSenderId().equals(com.example.smartchat.ui.ChatActivity.currentUserIdStatic) ? "assistant" : "user";
            List<Part> msgParts = new ArrayList<>();
            msgParts.add(new Part(m.getContent()));
            req.contents.add(new Content(role, msgParts));
        }
        Content styleContent = new Content();
        styleContent.role = "user";
        styleContent.parts.add(new Part(prompt.toString()));
        req.contents.add(styleContent);
        req.generationConfig = new GenerationConfig();
        req.generationConfig.temperature = 0.5; // more deterministic for suggestions
        return req;
    }

    /** Build request for summarization of a list of messages */
    public static GeminiRequest forSummarize(List<com.example.smartchat.models.Message> messages) {
        GeminiRequest req = new GeminiRequest();
        StringBuilder builder = new StringBuilder();
        builder.append("Summarize the following conversation in Vietnamese efficiently:\n");
        for (com.example.smartchat.models.Message m : messages) {
            builder.append(m.getContent()).append("\n");
        }
        Content c = new Content();
        c.role = "user";
        c.parts.add(new Part(builder.toString()));
        req.contents.add(c);
        req.generationConfig = new GenerationConfig();
        req.generationConfig.temperature = 0.3;
        return req;
    }

    /** Build request for translation */
    public static GeminiRequest forTranslate(String text, String targetLang) {
        GeminiRequest req = new GeminiRequest();
        String prompt = "Translate the following text to " + targetLang + ":\n" + text;
        Content c = new Content();
        c.role = "user";
        c.parts.add(new Part(prompt));
        req.contents.add(c);
        req.generationConfig = new GenerationConfig();
        req.generationConfig.temperature = 0.2;
        return req;
    }
}
