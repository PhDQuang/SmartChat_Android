package com.example.smartchat.models;

import java.util.HashMap;
import java.util.Map;

public class Message {
    private String id;
    private String senderId;
    private String content; // text or image/video URL
    private String type;    // text, image, video, audio, ai_suggestion
    private long timestamp;
    private Map<String, Boolean> deletedFor = new HashMap<>();
    private Map<String, String> reactions = new HashMap<>();

    public Message() {}

    public Message(String id, String senderId, String content, String type, long timestamp) {
        this.id = id;
        this.senderId = senderId;
        this.content = content;
        this.type = type;
        this.timestamp = timestamp;
    }

    // Getters & Setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public Map<String, Boolean> getDeletedFor() { return deletedFor; }
    public void setDeletedFor(Map<String, Boolean> deletedFor) { this.deletedFor = deletedFor; }
    public Map<String, String> getReactions() { return reactions; }
    public void setReactions(Map<String, String> reactions) { this.reactions = reactions; }

    // Convert to map for Firebase
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("senderId", senderId);
        map.put("content", content);
        map.put("type", type);
        map.put("timestamp", timestamp);
        map.put("deletedFor", deletedFor);
        map.put("reactions", reactions);
        return map;
    }
}
