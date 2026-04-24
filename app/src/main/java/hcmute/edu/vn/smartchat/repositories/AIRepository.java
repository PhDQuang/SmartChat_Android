package hcmute.edu.vn.smartchat.repositories;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.AIReplyResponse;
import hcmute.edu.vn.smartchat.models.Message;
import hcmute.edu.vn.smartchat.network.ApiClient;
import hcmute.edu.vn.smartchat.network.OpenAiModels;
import hcmute.edu.vn.smartchat.utils.PromptBuilder;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AIRepository {
    public void getSmartReplies(List<Message> messages, String currentUserName, String tone,
                                RepositoryCallback<AIReplyResponse> callback) {
        String prompt = PromptBuilder.buildSmartReplyPrompt(messages, currentUserName, tone);
        requestSingleText(prompt, new RepositoryCallback<String>() {
            @Override
            public void onSuccess(String data) {
                List<String> lines = new ArrayList<>();
                for (String line : data.split("\n")) {
                    String cleaned = line.replace("-", "").trim();
                    if (!cleaned.isEmpty()) {
                        lines.add(cleaned);
                    }
                }
                if (lines.size() > 3) {
                    lines = lines.subList(0, 3);
                }
                callback.onSuccess(new AIReplyResponse(lines));
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void summarizeMessages(List<Message> messages, RepositoryCallback<String> callback) {
        requestSingleText(PromptBuilder.buildSummaryPrompt(messages), callback);
    }

    public void translateText(String text, String sourceLanguage, String targetLanguage,
                              RepositoryCallback<String> callback) {
        requestSingleText(PromptBuilder.buildTranslationPrompt(text, sourceLanguage, targetLanguage), callback);
    }

    public void askAssistant(String userMessage, RepositoryCallback<String> callback) {
        requestSingleText(PromptBuilder.buildChatbotPrompt(userMessage), callback);
    }

    private void requestSingleText(String prompt, RepositoryCallback<String> callback) {
        if (TextUtils.isEmpty(prompt)) {
            callback.onError("Prompt rỗng.");
            return;
        }
        List<OpenAiModels.ChatMessageBody> messages = Arrays.asList(
                new OpenAiModels.ChatMessageBody("system", "You are a helpful assistant for SmartChat."),
                new OpenAiModels.ChatMessageBody("user", prompt)
        );
        OpenAiModels.ChatCompletionRequest request =
                new OpenAiModels.ChatCompletionRequest("gpt-4o-mini", messages, 0.7);

        ApiClient.getAiApiService().createChatCompletion(request)
                .enqueue(new Callback<OpenAiModels.ChatCompletionResponse>() {
                    @Override
                    public void onResponse(Call<OpenAiModels.ChatCompletionResponse> call,
                                           Response<OpenAiModels.ChatCompletionResponse> response) {
                        if (!response.isSuccessful() || response.body() == null
                                || response.body().getChoices() == null
                                || response.body().getChoices().isEmpty()
                                || response.body().getChoices().get(0).getMessage() == null) {
                            callback.onError("AI API lỗi hoặc phản hồi rỗng.");
                            return;
                        }
                        callback.onSuccess(response.body().getChoices().get(0).getMessage().getContent());
                    }

                    @Override
                    public void onFailure(Call<OpenAiModels.ChatCompletionResponse> call, Throwable t) {
                        callback.onError(t.getMessage() == null ? "Không thể gọi AI API." : t.getMessage());
                    }
                });
    }
}
