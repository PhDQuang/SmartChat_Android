package com.example.smartchat.models;

import java.util.Map;

public class ChatRoom {
    private String id;
    private Map<String, Boolean> participants;
    private String lastMessage;
    private long timestamp;
    private String name;
    private boolean isGroup;
    private Map<String, Integer> unreadCounts;
    private String avatarUrl;
    private Map<String, String> nicknames;

    public ChatRoom() {}

    public ChatRoom(String id, Map<String, Boolean> participants, String lastMessage, long timestamp) {
        this.id = id;
        this.participants = participants;
        this.lastMessage = lastMessage;
        this.timestamp = timestamp;
    }

    public ChatRoom(String id, Map<String, Boolean> participants, String lastMessage, long timestamp, String name, boolean isGroup) {
        this.id = id;
        this.participants = participants;
        this.lastMessage = lastMessage;
        this.timestamp = timestamp;
        this.name = name;
        this.isGroup = isGroup;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public Map<String, Boolean> getParticipants() { return participants; }
    public void setParticipants(Map<String, Boolean> participants) { this.participants = participants; }
    public String getLastMessage() { return lastMessage; }
    public void setLastMessage(String lastMessage) { this.lastMessage = lastMessage; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isGroup() { return isGroup; }
    public void setGroup(boolean group) { isGroup = group; }
    public Map<String, Integer> getUnreadCounts() { return unreadCounts; }
    public void setUnreadCounts(Map<String, Integer> unreadCounts) { this.unreadCounts = unreadCounts; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public Map<String, String> getNicknames() { return nicknames; }
    public void setNicknames(Map<String, String> nicknames) { this.nicknames = nicknames; }
}
