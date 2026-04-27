package com.example.smartchat.viewmodels;

import androidx.lifecycle.ViewModel;
import com.example.smartchat.repositories.OtpRepository;
import com.example.smartchat.repositories.AuthRepository;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;

public class AuthViewModel extends ViewModel {
    private AuthRepository authRepository;
    private OtpRepository otpRepository;

    public AuthViewModel() {
        authRepository = new AuthRepository();
        otpRepository = new OtpRepository();
    }

    public Task<AuthResult> login(String email, String password) {
        return authRepository.login(email, password);
    }

    public Task<AuthResult> register(String email, String password, String name) {
        return authRepository.register(email, password, name);
    }

    public Task<Void> resetPassword(String email) {
        return authRepository.resetPassword(email);
    }

    public Task<Void> resetPasswordWithOtpTrick(String email, String newPassword) {
        return authRepository.resetPasswordWithOtpTrick(email, newPassword);
    }

    /**
     * Gửi OTP tới email đăng ký.
     */
    public Task<Void> sendOtp(String email) {
        return otpRepository.sendOtp(email);
    }

    public Task<String> getOtp(String email) {
        return otpRepository.getOtp(email);
    }

    public FirebaseUser getCurrentUser() {
        return authRepository.getCurrentUser();
    }

    public void logout() {
        authRepository.logout();
    }
}
