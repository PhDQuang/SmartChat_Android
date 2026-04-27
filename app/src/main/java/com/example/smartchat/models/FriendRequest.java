package com.example.smartchat.models;

public class FriendRequest {
    private String senderId;
    private String senderName;
    private long timestamp;

    public FriendRequest() {}

    public FriendRequest(String senderId, String senderName, long timestamp) {
        this.senderId = senderId;
        this.senderName = senderName;
        this.timestamp = timestamp;
    }

    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
