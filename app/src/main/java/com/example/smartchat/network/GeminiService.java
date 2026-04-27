package com.example.smartchat.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface GeminiService {
    @POST("v1beta/models/gemini-pro:generateContent")
    Call<GeminiResponse> generate(
            @Header("Authorization") String apiKey,
            @Body GeminiRequest body);
}
