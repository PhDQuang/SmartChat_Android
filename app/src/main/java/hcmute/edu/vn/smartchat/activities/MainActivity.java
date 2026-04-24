package hcmute.edu.vn.smartchat.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.fragments.ChatListFragment;
import hcmute.edu.vn.smartchat.fragments.UsersFragment;
import hcmute.edu.vn.smartchat.repositories.AuthRepository;

public class MainActivity extends AppCompatActivity {
    private final AuthRepository authRepository = new AuthRepository();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        findViewById(R.id.btnAssistant).setOnClickListener(v ->
                startActivity(new Intent(this, AiAssistantActivity.class)));
        findViewById(R.id.btnProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ProfileActivity.class)));
        findViewById(R.id.btnCreateGroup).setOnClickListener(v ->
                startActivity(new Intent(this, GroupCreateActivity.class)));
        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            authRepository.logout();
            Intent intent = new Intent(this, LoginActivity.class);
            startActivity(intent);
            finishAffinity();
        });

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNav);
        bottomNavigationView.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_chats) {
                switchFragment(new ChatListFragment());
            } else {
                switchFragment(new UsersFragment());
            }
            return true;
        });

        if (savedInstanceState == null) {
            bottomNavigationView.setSelectedItemId(R.id.nav_chats);
        }
    }

    private void switchFragment(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }
}
