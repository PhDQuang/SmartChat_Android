package com.example.smartchat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.example.smartchat.databinding.ActivityOtpVerificationBinding;
import com.example.smartchat.viewmodels.AuthViewModel;

public class OtpVerificationActivity extends AppCompatActivity {

    private ActivityOtpVerificationBinding binding;
    private AuthViewModel authViewModel;
    private String email;
    private String password; // password passed from RegisterActivity for login after OTP verification
    private String name; // name passed if this is a registration flow
    private boolean isForgotPassword; // cờ đánh dấu luồng quên mật khẩu

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOtpVerificationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authViewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Retrieve data from Intent
        email = getIntent().getStringExtra("email");
        password = getIntent().getStringExtra("password");
        name = getIntent().getStringExtra("name");
        isForgotPassword = getIntent().getBooleanExtra("isForgotPassword", false);

        binding.btnVerify.setOnClickListener(v -> verifyOtp());
    }

    private void verifyOtp() {
        String enteredOtp = binding.etOtp.getText().toString().trim();
        if (enteredOtp.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập OTP", Toast.LENGTH_SHORT).show();
            return;
        }
        binding.progressBar.setVisibility(android.view.View.VISIBLE);
        // Retrieve stored OTP from Firestore via ViewModel
        authViewModel.getOtp(email)
                .addOnSuccessListener(storedOtp -> {
                    binding.progressBar.setVisibility(android.view.View.GONE);
                    if (enteredOtp.equals(storedOtp)) {
                        if (isForgotPassword) {
                            // Đây là luồng Quên mật khẩu
                            Intent intent = new Intent(OtpVerificationActivity.this, ResetPasswordActivity.class);
                            intent.putExtra("email", email);
                            startActivity(intent);
                            finish();
                        } else if (name != null && !name.isEmpty()) {
                            // Đây là luồng Đăng ký
                            authViewModel.register(email, password, name)
                                    .addOnSuccessListener(r -> goToMain())
                                    .addOnFailureListener(e -> {
                                        binding.progressBar.setVisibility(android.view.View.GONE);
                                        Toast.makeText(this, "Đăng ký thất bại: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    });
                        } else {
                            // Đây là luồng Đăng nhập / Xác thực
                            authViewModel.login(email, password)
                                    .addOnSuccessListener(r -> goToMain())
                                    .addOnFailureListener(e -> {
                                        binding.progressBar.setVisibility(android.view.View.GONE);
                                        Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    });
                        }
                    } else {
                        Toast.makeText(this, "OTP không đúng", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    binding.progressBar.setVisibility(android.view.View.GONE);
                    if (e.getMessage() != null && e.getMessage().contains("EXPIRED")) {
                        Toast.makeText(this, "Mã OTP đã hết hạn (quá 10 phút), vui lòng đăng ký lại!", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "Lấy OTP thất bại: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void goToMain() {
        startActivity(new Intent(OtpVerificationActivity.this, MainActivity.class));
        finish();
    }
}
