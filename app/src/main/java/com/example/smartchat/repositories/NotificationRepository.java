package com.example.smartchat.repositories;

import android.content.Context;
import android.util.Log;
import com.example.smartchat.network.FcmApiService;
import com.example.smartchat.network.FcmNotificationRequest;
import com.example.smartchat.network.RetrofitClient;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.database.FirebaseDatabase;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class NotificationRepository {
    private static final String TAG = "NotificationRepo";
    private FcmApiService fcmApiService;
    private Context context;
    private ExecutorService executorService = Executors.newSingleThreadExecutor();
    private String projectId = "smartchatai-a4bdc"; // Updated to match your JSON and google-services.json

    public NotificationRepository(Context context) {
        this.context = context.getApplicationContext();
        fcmApiService = RetrofitClient.getClient("https://fcm.googleapis.com/").create(FcmApiService.class);
    }

    private void getAccessToken(TokenCallback callback) {
        executorService.execute(() -> {
            try {
                InputStream is = context.getAssets().open("service-account.json");
                GoogleCredentials credentials = GoogleCredentials.fromStream(is)
                        .createScoped(Arrays.asList("https://www.googleapis.com/auth/cloud-platform"));
                credentials.refreshIfExpired();
                callback.onTokenReceived("Bearer " + credentials.getAccessToken().getTokenValue());
            } catch (Exception e) {
                Log.e(TAG, "Error getting access token", e);
                callback.onError(e);
            }
        });
    }

    interface TokenCallback {
        void onTokenReceived(String token);
        void onError(Exception e);
    }

    public void sendPushNotification(String receiverId, String title, String body, Map<String, String> extraData) {
        FirebaseDatabase.getInstance().getReference("users").child(receiverId).child("fcmToken")
                .get().addOnSuccessListener(snapshot -> {
                    String token = snapshot.getValue(String.class);
                    if (token != null && !token.isEmpty()) {
                        getAccessToken(new TokenCallback() {
                            @Override
                            public void onTokenReceived(String accessToken) {
                                FcmNotificationRequest.NotificationData notification = new FcmNotificationRequest.NotificationData(title, body);
                                FcmNotificationRequest request = new FcmNotificationRequest(token, notification, extraData);

                                fcmApiService.sendNotification(projectId, accessToken, request).enqueue(new Callback<ResponseBody>() {
                                    @Override
                                    public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                                        if (response.isSuccessful()) {
                                            Log.d(TAG, "Notification sent successfully via v1 to " + receiverId);
                                        } else {
                                            try {
                                                Log.e(TAG, "Failed v1: " + response.code() + " " + response.errorBody().string());
                                            } catch (Exception e) {}
                                        }
                                    }

                                    @Override
                                    public void onFailure(Call<ResponseBody> call, Throwable t) {
                                        Log.e(TAG, "Error sending v1 notification", t);
                                    }
                                });
                            }

                            @Override
                            public void onError(Exception e) {
                                Log.e(TAG, "Token error", e);
                            }
                        });
                    }
                });
    }

    public void sendNewMessageNotification(String receiverId, String senderName, String messageText, String chatId) {
        Map<String, String> data = new HashMap<>();
        data.put("chatId", chatId);
        data.put("title", "Tin nhắn mới từ " + senderName);
        data.put("body", messageText);
        sendPushNotification(receiverId, "Tin nhắn mới từ " + senderName, messageText, data);
    }

    public void sendFriendRequestNotification(String receiverId, String senderName) {
        Map<String, String> data = new HashMap<>();
        data.put("title", "Lời mời kết bạn");
        data.put("body", senderName + " đã gửi cho bạn một lời mời kết bạn.");
        sendPushNotification(receiverId, "Lời mời kết bạn", senderName + " đã gửi cho bạn một lời mời kết bạn.", data);
    }
}
