package hcmute.edu.vn.smartchat.repositories;

import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;

import hcmute.edu.vn.smartchat.firebase.FirebaseManager;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.User;

public class AuthRepository {
    private final FirebaseManager firebaseManager = FirebaseManager.getInstance();

    public FirebaseUser getCurrentUser() {
        return firebaseManager.getAuth().getCurrentUser();
    }

    public void login(String email, String password, RepositoryCallback<FirebaseUser> callback) {
        firebaseManager.getAuth().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> callback.onSuccess(authResult.getUser()))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void register(final String name, final String email, String password,
                         final RepositoryCallback<FirebaseUser> callback) {
        firebaseManager.getAuth().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(authResult -> saveUserProfile(authResult, name, email, callback))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    private void saveUserProfile(AuthResult authResult, String name, String email,
                                 RepositoryCallback<FirebaseUser> callback) {
        FirebaseUser firebaseUser = authResult.getUser();
        if (firebaseUser == null) {
            callback.onError("Không tạo được tài khoản.");
            return;
        }
        User user = new User(firebaseUser.getUid(), name, email, "", "Đang hoạt động");
        firebaseManager.getDatabase().child("users").child(firebaseUser.getUid()).setValue(user)
                .addOnSuccessListener(unused -> callback.onSuccess(firebaseUser))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void logout() {
        firebaseManager.getAuth().signOut();
    }
}
