package hcmute.edu.vn.smartchat.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.repositories.AuthRepository;

public class SplashActivity extends AppCompatActivity {
    private final AuthRepository authRepository = new AuthRepository();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Intent intent = authRepository.getCurrentUser() == null
                    ? new Intent(this, LoginActivity.class)
                    : new Intent(this, MainActivity.class);
            startActivity(intent);
            finish();
        }, 1200);
    }
}
