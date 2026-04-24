package hcmute.edu.vn.smartchat.repositories;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

import hcmute.edu.vn.smartchat.firebase.FirebaseManager;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.User;

public class UserRepository {
    private final FirebaseManager firebaseManager = FirebaseManager.getInstance();

    public void getCurrentUser(RepositoryCallback<User> callback) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            callback.onError("Chưa đăng nhập");
            return;
        }
        firebaseManager.getDatabase().child("users").child(uid)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User user = snapshot.getValue(User.class);
                        if (user == null) {
                            callback.onError("Không tìm thấy thông tin người dùng");
                        } else {
                            callback.onSuccess(user);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.getMessage());
                    }
                });
    }

    public void observeUsers(RepositoryCallback<List<User>> callback) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        firebaseManager.getDatabase().child("users")
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<User> users = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            User user = child.getValue(User.class);
                            if (user != null && (currentUid == null || !currentUid.equals(user.getUid()))) {
                                users.add(user);
                            }
                        }
                        callback.onSuccess(users);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.getMessage());
                    }
                });
    }

    public void updateProfile(User user, RepositoryCallback<Boolean> callback) {
        firebaseManager.getDatabase().child("users").child(user.getUid())
                .setValue(user)
                .addOnSuccessListener(unused -> callback.onSuccess(true))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }
}
