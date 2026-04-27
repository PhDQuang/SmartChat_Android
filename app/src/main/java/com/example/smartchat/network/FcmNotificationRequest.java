package com.example.smartchat.network;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

public class FcmNotificationRequest {
    @SerializedName("message")
    private MessageWrapper message;

    public FcmNotificationRequest(String to, NotificationData notification, Map<String, String> data) {
        this.message = new MessageWrapper(to, notification, data);
    }

    public static class MessageWrapper {
        @SerializedName("token")
        private String token;

        @SerializedName("notification")
        private NotificationData notification;

        @SerializedName("data")
        private Map<String, String> data;

        public MessageWrapper(String token, NotificationData notification, Map<String, String> data) {
            this.token = token;
            this.notification = notification;
            this.data = data;
        }
    }

    public static class NotificationData {
        @SerializedName("title")
        private String title;
        @SerializedName("body")
        private String body;

        public NotificationData(String title, String body) {
            this.title = title;
            this.body = body;
        }
    }
}
