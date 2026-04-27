package com.example.smartchat.repositories;

import android.content.Context;
import android.net.Uri;
import java.util.concurrent.CompletableFuture;

public class MediaRepository {
    public CompletableFuture<Uri> uploadImage(Context context, String chatId, Uri fileUri) {
        CompletableFuture<Uri> future = new CompletableFuture<>();
        ImgbbRepository imgbbRepo = new ImgbbRepository();
        imgbbRepo.uploadImage(context, fileUri).whenComplete((url, exception) -> {
            if (exception != null) {
                future.completeExceptionally(exception);
            } else {
                future.complete(Uri.parse(url));
            }
        });
        return future;
    }
}
