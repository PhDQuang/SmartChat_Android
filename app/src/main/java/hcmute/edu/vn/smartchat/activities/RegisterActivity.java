package hcmute.edu.vn.smartchat.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseUser;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.repositories.AuthRepository;
import hcmute.edu.vn.smartchat.utils.UiUtils;
import hcmute.edu.vn.smartchat.utils.ValidationUtils;

public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText edtName;
    private TextInputEditText edtEmail;
    private TextInputEditText edtPassword;
    private final AuthRepository authRepository = new AuthRepository();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        edtName = findViewById(R.id.edtName);
        edtEmail = findViewById(R.id.edtEmail);
        edtPassword = findViewById(R.id.edtPassword);

        findViewById(R.id.btnRegister).setOnClickListener(v -> register());
        findViewById(R.id.tvGoLogin).setOnClickListener(v -> finish());
    }

    private void register() {
        String name = edtName.getText() == null ? "" : edtName.getText().toString().trim();
        String email = edtEmail.getText() == null ? "" : edtEmail.getText().toString().trim();
        String password = edtPassword.getText() == null ? "" : edtPassword.getText().toString().trim();

        if (ValidationUtils.isBlank(name)) {
            UiUtils.toast(this, "Nhập tên của bạn");
            return;
        }
        if (!ValidationUtils.isValidEmail(email)) {
            UiUtils.toast(this, "Email không hợp lệ");
            return;
        }
        if (!ValidationUtils.isValidPassword(password)) {
            UiUtils.toast(this, "Mật khẩu tối thiểu 6 ký tự");
            return;
        }
        findViewById(R.id.progressBar).setVisibility(android.view.View.VISIBLE);
        authRepository.register(name, email, password, new RepositoryCallback<FirebaseUser>() {
            @Override
            public void onSuccess(FirebaseUser data) {
                findViewById(R.id.progressBar).setVisibility(android.view.View.GONE);
                startActivity(new Intent(RegisterActivity.this, MainActivity.class));
                finishAffinity();
            }

            @Override
            public void onError(String message) {
                findViewById(R.id.progressBar).setVisibility(android.view.View.GONE);
                UiUtils.toast(RegisterActivity.this, message);
            }
        });
    }
}
