package com.example.smartchat.models;

public class Moment {
    private String id;
    private String userId;
    private String userName;
    private String userAvatar;
    private String imageUrl;
    private String caption;
    private long timestamp;
    private java.util.Map<String, Boolean> likes = new java.util.HashMap<>();
    private int commentCount;

    public Moment() {}

    public Moment(String id, String userId, String userName, String userAvatar, String imageUrl, String caption, long timestamp) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.userAvatar = userAvatar;
        this.imageUrl = imageUrl;
        this.caption = caption;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getUserAvatar() { return userAvatar; }
    public void setUserAvatar(String userAvatar) { this.userAvatar = userAvatar; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public java.util.Map<String, Boolean> getLikes() { return likes; }
    public void setLikes(java.util.Map<String, Boolean> likes) { this.likes = likes; }

    public int getCommentCount() { return commentCount; }
    public void setCommentCount(int commentCount) { this.commentCount = commentCount; }
}
