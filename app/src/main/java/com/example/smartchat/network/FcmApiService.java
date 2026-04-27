package com.example.smartchat.network;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;

public interface FcmApiService {
    @Headers({
            "Content-Type:application/json"
    })
    @POST("v1/projects/{projectId}/messages:send")
    Call<ResponseBody> sendNotification(
            @retrofit2.http.Path("projectId") String projectId,
            @Header("Authorization") String accessToken,
            @Body FcmNotificationRequest request
    );
}
