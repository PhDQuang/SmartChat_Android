package hcmute.edu.vn.smartchat.activities;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

import de.hdodenhof.circleimageview.CircleImageView;
import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.User;
import hcmute.edu.vn.smartchat.repositories.UserRepository;
import hcmute.edu.vn.smartchat.utils.UiUtils;

public class ProfileActivity extends AppCompatActivity {
    private final UserRepository userRepository = new UserRepository();
    private User currentUser;
    private TextInputEditText edtName;
    private TextInputEditText edtEmail;
    private TextInputEditText edtStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        CircleImageView ivAvatar = findViewById(R.id.ivAvatar);
        ivAvatar.setImageResource(R.drawable.ic_user_avatar);
        edtName = findViewById(R.id.edtName);
        edtEmail = findViewById(R.id.edtEmail);
        edtStatus = findViewById(R.id.edtStatus);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> saveProfile());
        loadProfile();
    }

    private void loadProfile() {
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        userRepository.getCurrentUser(new RepositoryCallback<User>() {
            @Override
            public void onSuccess(User data) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                currentUser = data;
                edtName.setText(data.getName());
                edtEmail.setText(data.getEmail());
                edtStatus.setText(data.getStatus());
            }

            @Override
            public void onError(String message) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                UiUtils.toast(ProfileActivity.this, message);
            }
        });
    }

    private void saveProfile() {
        if (currentUser == null) {
            return;
        }
        currentUser.setName(edtName.getText() == null ? "" : edtName.getText().toString().trim());
        currentUser.setStatus(edtStatus.getText() == null ? "" : edtStatus.getText().toString().trim());
        userRepository.updateProfile(currentUser, new RepositoryCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
                UiUtils.toast(ProfileActivity.this, "Đã cập nhật hồ sơ");
            }

            @Override
            public void onError(String message) {
                UiUtils.toast(ProfileActivity.this, message);
            }
        });
    }
}
