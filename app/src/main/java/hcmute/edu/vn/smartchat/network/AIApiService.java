package hcmute.edu.vn.smartchat.network;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;

public interface AIApiService {
    @Headers("Content-Type: application/json")
    @POST("v1/chat/completions")
    Call<OpenAiModels.ChatCompletionResponse> createChatCompletion(
            @Body OpenAiModels.ChatCompletionRequest request
    );
}
