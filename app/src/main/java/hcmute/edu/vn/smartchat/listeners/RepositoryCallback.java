package hcmute.edu.vn.smartchat.listeners;

public interface RepositoryCallback<T> {
    void onSuccess(T data);

    void onError(String message);
}
