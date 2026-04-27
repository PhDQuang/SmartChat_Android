package com.example.smartchat.repositories;

import com.example.smartchat.BuildConfig;
import com.example.smartchat.network.GeminiApiService;
import com.example.smartchat.network.GeminiRequest;
import com.example.smartchat.network.GeminiResponse;
import com.example.smartchat.network.RetrofitClient;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AiRepository {
    private GeminiApiService apiService;

    public AiRepository() {
        apiService = RetrofitClient.getClient().create(GeminiApiService.class);
    }

    public void getSmartReplies(String incomingMessage, String style, final OnAiResponseListener listener) {
        String prompt = "Bạn là trợ lý AI trong một ứng dụng nhắn tin. " +
                "Người dùng vừa nhận được tin nhắn sau: \"" + incomingMessage + "\". " +
                "Hãy đưa ra đúng 3 câu gợi ý trả lời ngắn gọn, tự nhiên theo phong cách \"" + style + "\". " +
                "BẮT BUỘC trả về kết quả theo định dạng: Câu 1|Câu 2|Câu 3 " +
                "(Tuyệt đối không giải thích, không dùng gạch đầu dòng, chỉ trả về 3 câu ngăn cách bằng dấu |).";

        List<GeminiRequest.Part> parts = new ArrayList<>();
        parts.add(new GeminiRequest.Part(prompt));

        List<GeminiRequest.Content> contents = new ArrayList<>();
        contents.add(new GeminiRequest.Content("user", parts));

        GeminiRequest request = new GeminiRequest(contents);

        apiService.generateContent(BuildConfig.GEMINI_API_KEY, request).enqueue(new Callback<GeminiResponse>() {
            @Override
            public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String rawText = response.body().getFirstText().trim();
                    // Parse rawText split by "|"
                    String[] suggestions = rawText.split("\\|");
                    List<String> result = new ArrayList<>();
                    for (String s : suggestions) {
                        String clean = s.trim();
                        if (!clean.isEmpty()) result.add(clean);
                    }
                    listener.onSuccess(result);
                } else {
                    try {
                        String errorBody = response.errorBody() != null ? response.errorBody().string() : "Unknown error";
                        // Parse JSON to get message
                        try {
                            org.json.JSONObject jsonObject = new org.json.JSONObject(errorBody);
                            String msg = jsonObject.getJSONObject("error").getString("message");
                            listener.onError(msg);
                        } catch (Exception e) {
                            listener.onError("API Error " + response.code() + ": " + errorBody);
                        }
                    } catch (Exception e) {
                        listener.onError("API Error: " + response.code());
                    }
                }
            }

            @Override
            public void onFailure(Call<GeminiResponse> call, Throwable t) {
                listener.onError("Network Error: " + t.getMessage());
            }
        });
    }

    public interface OnAiResponseListener {
        void onSuccess(List<String> suggestions);
        void onError(String error);
    }
    public void summarizeConversation(String chatHistory, final OnAiResponseListener listener) {
        String prompt = "Dưới đây là một đoạn hội thoại giữa 2 người.\n" +
                chatHistory + "\n" +
                "Hãy tóm tắt ngắn gọn đoạn hội thoại trên trong khoảng 2-3 câu, cho biết họ đang nói về chủ đề gì và có kết luận/quyết định gì không.";

        sendPromptToGemini(prompt, listener);
    }

    public void translateMessage(String text, String targetLanguage, final OnAiResponseListener listener) {
        String prompt = "Dịch chính xác câu sau sang " + targetLanguage + " (chỉ trả về kết quả dịch, không giải thích gì thêm):\n\"" + text + "\"";
        sendPromptToGemini(prompt, listener);
    }

    public void chatWithBot(String prompt, final OnAiResponseListener listener) {
        sendPromptToGemini(prompt, listener);
    }

    public void getCustomSuggestions(String chatHistory, String customPrompt, final OnAiResponseListener listener) {
        String prompt = "Bạn là trợ lý AI trong ứng dụng nhắn tin. Dưới đây là bối cảnh đoạn hội thoại gần đây:\n" +
                chatHistory + "\n\n" +
                "Người dùng muốn bạn thực hiện yêu cầu sau để đưa ra câu trả lời cho họ: \"" + customPrompt + "\".\n" +
                "Hãy đưa ra đúng 3 câu gợi ý trả lời ngắn gọn, tự nhiên, đúng trọng tâm yêu cầu.\n" +
                "BẮT BUỘC trả về kết quả theo định dạng: Câu 1|Câu 2|Câu 3 " +
                "(Tuyệt đối không giải thích, không dùng gạch đầu dòng, chỉ trả về 3 câu ngăn cách bằng dấu |).";

        List<GeminiRequest.Part> parts = new ArrayList<>();
        parts.add(new GeminiRequest.Part(prompt));

        List<GeminiRequest.Content> contents = new ArrayList<>();
        contents.add(new GeminiRequest.Content("user", parts));

        GeminiRequest request = new GeminiRequest(contents);

        apiService.generateContent(BuildConfig.GEMINI_API_KEY, request).enqueue(new Callback<GeminiResponse>() {
            @Override
            public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String rawText = response.body().getFirstText().trim();
                    String[] suggestions = rawText.split("\\|");
                    List<String> result = new ArrayList<>();
                    for (String s : suggestions) {
                        String clean = s.trim();
                        if (!clean.isEmpty()) result.add(clean);
                    }
                    listener.onSuccess(result);
                } else {
                    listener.onError("API Error");
                }
            }

            @Override
            public void onFailure(Call<GeminiResponse> call, Throwable t) {
                listener.onError(t.getMessage());
            }
        });
    }

    private void sendPromptToGemini(String prompt, final OnAiResponseListener listener) {
        List<GeminiRequest.Part> parts = new ArrayList<>();
        parts.add(new GeminiRequest.Part(prompt));

        List<GeminiRequest.Content> contents = new ArrayList<>();
        contents.add(new GeminiRequest.Content("user", parts));

        GeminiRequest request = new GeminiRequest(contents);

        apiService.generateContent(BuildConfig.GEMINI_API_KEY, request).enqueue(new Callback<GeminiResponse>() {
            @Override
            public void onResponse(Call<GeminiResponse> call, Response<GeminiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String result = response.body().getCandidates().get(0).getContent().getParts().get(0).getText();
                        // For generic prompt, we just return the full text as a list with 1 item
                        List<String> results = new ArrayList<>();
                        results.add(result.trim());
                        listener.onSuccess(results);
                    } catch (Exception e) {
                        listener.onError("Failed to parse response");
                    }
                } else {
                    try {
                        String errorBody = response.errorBody() != null ? response.errorBody().string() : "Unknown error";
                        try {
                            org.json.JSONObject jsonObject = new org.json.JSONObject(errorBody);
                            String msg = jsonObject.getJSONObject("error").getString("message");
                            listener.onError(msg);
                        } catch (Exception e) {
                            listener.onError("API Error " + response.code() + ": " + errorBody);
                        }
                    } catch (Exception e) {
                        listener.onError("API Error: " + response.code());
                    }
                }
            }

            @Override
            public void onFailure(Call<GeminiResponse> call, Throwable t) {
                listener.onError(t.getMessage());
            }
        });
    }
}
