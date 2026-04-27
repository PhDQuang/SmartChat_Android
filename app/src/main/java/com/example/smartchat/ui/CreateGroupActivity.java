package com.example.smartchat.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartchat.databinding.ActivityCreateGroupBinding;
import com.example.smartchat.models.ChatRoom;
import com.example.smartchat.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CreateGroupActivity extends AppCompatActivity {

    private ActivityCreateGroupBinding binding;
    private SelectableUsersAdapter adapter;
    private String currentUserId;
    private DatabaseReference usersRef;
    private DatabaseReference chatsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCreateGroupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            binding.toolbar.setNavigationOnClickListener(v -> finish());
        }

        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        usersRef = FirebaseDatabase.getInstance().getReference("users");
        chatsRef = FirebaseDatabase.getInstance().getReference("chats");

        adapter = new SelectableUsersAdapter();
        binding.recyclerViewUsers.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewUsers.setAdapter(adapter);

        fetchFriends();

        binding.btnCreate.setOnClickListener(v -> {
            String groupName = binding.etGroupName.getText().toString().trim();
            Set<String> selectedIds = adapter.getSelectedUserIds();

            if (groupName.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập tên nhóm", Toast.LENGTH_SHORT).show();
                return;
            }

            if (selectedIds.isEmpty()) {
                Toast.makeText(this, "Vui lòng chọn ít nhất 1 thành viên", Toast.LENGTH_SHORT).show();
                return;
            }

            createGroup(groupName, selectedIds);
        });
    }

    private void fetchFriends() {
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<User> users = new ArrayList<>();
                for (DataSnapshot data : snapshot.getChildren()) {
                    User user = data.getValue(User.class);
                    if (user != null && !user.getId().equals(currentUserId)) {
                        users.add(user);
                    }
                }
                adapter.setUsers(users);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void createGroup(String groupName, Set<String> selectedIds) {
        String groupId = chatsRef.push().getKey();
        if (groupId == null) return;

        Map<String, Boolean> participants = new HashMap<>();
        participants.put(currentUserId, true);
        for (String id : selectedIds) {
            participants.put(id, true);
        }

        ChatRoom groupChat = new ChatRoom(groupId, participants, "Nhóm vừa được tạo", System.currentTimeMillis(), groupName, true);

        chatsRef.child(groupId).setValue(groupChat).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Intent intent = new Intent(this, ChatActivity.class);
                intent.putExtra("CHAT_ID", groupId);
                intent.putExtra("OTHER_USER_NAME", groupName);
                startActivity(intent);
                finish();
            } else {
                Toast.makeText(this, "Lỗi tạo nhóm", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
