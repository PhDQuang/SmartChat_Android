package com.example.smartchat.repositories;

import com.example.smartchat.models.User;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

public class AuthRepository {
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    public AuthRepository() {
        mAuth = FirebaseAuth.getInstance();
        mDatabase = FirebaseDatabase.getInstance().getReference();
    }

    public Task<AuthResult> login(String email, String password) {
        return mAuth.signInWithEmailAndPassword(email, password);
    }

    public Task<AuthResult> register(String email, String password, String name) {
        return mAuth.createUserWithEmailAndPassword(email, password)
                .continueWithTask(task -> {
                    if (task.isSuccessful() && task.getResult().getUser() != null) {
                        FirebaseUser firebaseUser = task.getResult().getUser();
                        User user = new User(firebaseUser.getUid(), name, email, "", password); // Lưu mật khẩu
                        return mDatabase.child("users").child(firebaseUser.getUid()).setValue(user)
                                .continueWith(dbTask -> task.getResult());
                    } else {
                        throw task.getException();
                    }
                });
    }

    public Task<Void> resetPassword(String email) {
        return mAuth.sendPasswordResetEmail(email);
    }

    public Task<Void> resetPasswordWithOtpTrick(String email, String newPassword) {
        TaskCompletionSource<Void> tcs = new TaskCompletionSource<>();
        // Lấy password cũ từ DB để đăng nhập ngầm
        mDatabase.child("users").orderByChild("email").equalTo(email)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            DataSnapshot userSnap = snapshot.getChildren().iterator().next();
                            String oldPassword = userSnap.child("password").getValue(String.class);
                            if (oldPassword == null) {
                                tcs.setException(new Exception("Tài khoản chưa được đồng bộ mật khẩu, không thể đổi bằng cách này."));
                                return;
                            }
                            // Đăng nhập ngầm
                            mAuth.signInWithEmailAndPassword(email, oldPassword)
                                    .addOnSuccessListener(authResult -> {
                                        // Cập nhật mật khẩu trên Firebase Auth
                                        mAuth.getCurrentUser().updatePassword(newPassword)
                                                .addOnSuccessListener(aVoid -> {
                                                    // Cập nhật mật khẩu trên Database
                                                    userSnap.getRef().child("password").setValue(newPassword)
                                                            .addOnSuccessListener(aVoid2 -> {
                                                                mAuth.signOut();
                                                                tcs.setResult(null);
                                                            })
                                                            .addOnFailureListener(tcs::setException);
                                                })
                                                .addOnFailureListener(tcs::setException);
                                    })
                                    .addOnFailureListener(tcs::setException);
                        } else {
                            tcs.setException(new Exception("Email không tồn tại trong hệ thống."));
                        }
                    }

                    @Override
                    public void onCancelled(DatabaseError error) {
                        tcs.setException(error.toException());
                    }
                });
        return tcs.getTask();
    }

    public FirebaseUser getCurrentUser() {
        return mAuth.getCurrentUser();
    }

    public void logout() {
        mAuth.signOut();
    }

    public void updateFcmToken(String token) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null && token != null) {
            mDatabase.child("users").child(user.getUid()).child("fcmToken").setValue(token);
        }
    }
}
