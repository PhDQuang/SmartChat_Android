package com.example.smartchat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.example.smartchat.databinding.ActivityUsersBinding;
import com.example.smartchat.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.example.smartchat.ui.UsersAdapter;
import java.util.ArrayList;
import java.util.List;

public class UsersActivity extends AppCompatActivity {

    private ActivityUsersBinding binding;
    private UsersAdapter usersAdapter;
    private DatabaseReference usersRef;
    private String currentUserId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityUsersBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Chọn bạn bè");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        usersRef = FirebaseDatabase.getInstance().getReference("users");

        setupRecyclerView();

        binding.btnSearch.setOnClickListener(v -> {
            String email = binding.etSearchEmail.getText().toString().trim();
            if (!email.isEmpty()) {
                searchUserByEmail(email);
            } else {
                Toast.makeText(this, "Vui lòng nhập email", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupRecyclerView() {
        usersAdapter = new UsersAdapter(new UsersAdapter.OnUserClickListener() {
            @Override
            public void onUserClicked(User user) {
                // Generate a unique chat room ID for these two users
                String chatRoomId;
                if (currentUserId.compareTo(user.getId()) < 0) {
                    chatRoomId = currentUserId + "_" + user.getId();
                } else {
                    chatRoomId = user.getId() + "_" + currentUserId;
                }

                Intent intent = new Intent(UsersActivity.this, ChatActivity.class);
                intent.putExtra("CHAT_ID", chatRoomId);
                intent.putExtra("OTHER_USER_NAME", user.getName());
                startActivity(intent);
                finish();
            }

            @Override
            public void onUserLongClicked(User user) {
                // Do nothing on long click in search activity
            }
        });
        binding.recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewUsers.setAdapter(usersAdapter);
    }

    private void searchUserByEmail(String email) {
        binding.progressBar.setVisibility(View.VISIBLE);
        usersRef.orderByChild("email").equalTo(email).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                binding.progressBar.setVisibility(View.GONE);
                List<User> users = new ArrayList<>();
                for (DataSnapshot dataSnapshot : snapshot.getChildren()) {
                    User user = dataSnapshot.getValue(User.class);
                    if (user != null && !user.getId().equals(currentUserId)) {
                        users.add(user);
                    }
                }
                
                usersAdapter.setUsers(users);
                
                if (users.isEmpty()) {
                    binding.tvNoUsers.setText("Không tìm thấy người dùng nào với email này");
                    binding.tvNoUsers.setVisibility(View.VISIBLE);
                } else {
                    binding.tvNoUsers.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(UsersActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
