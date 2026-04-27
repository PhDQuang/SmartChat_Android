package com.example.smartchat.repositories;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

import org.json.JSONObject;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
public class OtpRepository {
    private final CollectionReference otpCollection;

    public OtpRepository() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        otpCollection = db.collection("otps");
    }

    /**
     * Generates a 6‑digit OTP, stores it in Firestore under the document key equal to the email.
     * Overwrites any existing OTP for that email.
     */
    private final OkHttpClient client = new OkHttpClient();

    /**
     * Sends an email containing the OTP code to the specified address using EmailJS REST API.
     */
    private Task<Void> sendEmail(String toEmail, String code) {
        TaskCompletionSource<Void> tcs = new TaskCompletionSource<>();

        try {
            JSONObject json = new JSONObject();
            json.put("service_id", "service_gh9h1ao");
            json.put("template_id", "template_jx74t2a");
            json.put("user_id", "lHoFyrkYdkd7cRozL");
            
            JSONObject templateParams = new JSONObject();
            templateParams.put("to_email", toEmail);
            templateParams.put("code", code);
            
            json.put("template_params", templateParams);

            RequestBody body = RequestBody.create(json.toString(), MediaType.parse("application/json; charset=utf-8"));
            Request request = new Request.Builder()
                    .url("https://api.emailjs.com/api/v1.0/email/send")
                    .post(body)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    tcs.setException(e);
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        tcs.setResult(null);
                    } else {
                        String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                        tcs.setException(new Exception("Lỗi EmailJS: " + errorBody));
                    }
                }
            });
        } catch (Exception e) {
            tcs.setException(e);
        }

        return tcs.getTask();
    }

    public Task<Void> sendOtp(String email) {
        String code = String.format("%06d", new Random().nextInt(1_000_000));
        Map<String, Object> data = new HashMap<>();
        data.put("code", code);
        data.put("timestamp", System.currentTimeMillis());
        String docId = android.util.Base64.encodeToString(email.getBytes(), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP);
        // First write OTP to Firestore, then send email
        return otpCollection.document(docId).set(data)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        return Tasks.forException(task.getException());
                    }
                    // Firestore write succeeded, now send email
                    return sendEmail(email, code);
                });
    }

    /**
     * Retrieves the stored OTP code for the given email.
     */
    public Task<String> getOtp(String email) {
        String docId = android.util.Base64.encodeToString(email.getBytes(), android.util.Base64.URL_SAFE | android.util.Base64.NO_WRAP);
        return otpCollection.document(docId).get().continueWith(task -> {
            if (task.isSuccessful() && task.getResult().exists()) {
                Long timestamp = task.getResult().getLong("timestamp");
                if (timestamp != null) {
                    long currentTime = System.currentTimeMillis();
                    // 10 phút = 10 * 60 * 1000 = 600,000 ms
                    if (currentTime - timestamp > 600000) {
                        throw new Exception("EXPIRED");
                    }
                }
                return task.getResult().getString("code");
            }
            return null;
        });
    }
}
