package com.example.smartchat.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartchat.R;
import com.example.smartchat.databinding.ActivityMainBinding;
import com.example.smartchat.models.ChatRoom;
import com.example.smartchat.models.FriendRequest;
import com.example.smartchat.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.firebase.messaging.FirebaseMessaging;
import com.example.smartchat.repositories.AuthRepository;
import android.Manifest;
import android.content.pm.PackageManager;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ChatListAdapter chatAdapter;
    private UsersAdapter friendsAdapter;
    private FriendRequestAdapter requestsAdapter;
    private List<User> friendList = new ArrayList<>();
    private List<ChatRoom> chatRoomList = new ArrayList<>();
    private Map<String, String> nicknameMap = new HashMap<>();
    private String currentUserId;
    private String currentUserName;
    private FirebaseAuth mAuth;
    private MomentsAdapter momentsAdapter;
    private List<com.example.smartchat.models.Moment> momentList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Load theme from SharedPreferences
        android.content.SharedPreferences prefs = getSharedPreferences("Settings", MODE_PRIVATE);
        boolean isDarkMode = prefs.getBoolean("DarkMode", false);
        if (isDarkMode) {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        
        setSupportActionBar(binding.toolbar);

        mAuth = FirebaseAuth.getInstance();
        if (mAuth.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        currentUserId = mAuth.getCurrentUser().getUid();
        
        // Lấy thông tin user của mình
        FirebaseDatabase.getInstance().getReference("users").child(currentUserId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User currentUser = snapshot.getValue(User.class);
                        if (currentUser != null) {
                            currentUserName = currentUser.getName();
                            if (binding.tvSettingsName != null) {
                                binding.tvSettingsName.setText(currentUserName != null ? currentUserName : "Người dùng");
                            }
                            if (currentUser.getAvatarUrl() != null && !currentUser.getAvatarUrl().isEmpty() && binding.ivSettingsAvatar != null) {
                                com.bumptech.glide.Glide.with(MainActivity.this)
                                        .load(currentUser.getAvatarUrl())
                                        .into(binding.ivSettingsAvatar);
                            }
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });

        setupRecyclerViews();
        fetchChatRooms();
        fetchFriends();
        fetchFriendRequests(); // Lắng nghe lời mời kết bạn mới
        loadCurrentUserAvatar();

        // Nút Đổi ảnh đại diện
        binding.btnChangeAvatar.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, 2002);
        });

        // Switch Chế độ tối
        binding.switchDarkMode.setChecked(isDarkMode);
        binding.switchDarkMode.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("DarkMode", isChecked).apply();
            if (isChecked) {
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES);
            } else {
                androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
            }
            // Không cần gọi recreate() ở đây vì setDefaultNightMode sẽ tự động làm mới các activity
        });

        // Navigation Menu
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            binding.recyclerViewChats.setVisibility(id == R.id.nav_chat ? View.VISIBLE : View.GONE);
            binding.layoutFriends.setVisibility(id == R.id.nav_friends ? View.VISIBLE : View.GONE);
            binding.layoutSettings.setVisibility(id == R.id.nav_settings ? View.VISIBLE : View.GONE);
            binding.layoutMoments.setVisibility(id == R.id.nav_moments ? View.VISIBLE : View.GONE);
            
            binding.layoutSearch.setVisibility((id == R.id.nav_chat || id == R.id.nav_friends) ? View.VISIBLE : View.GONE);
            binding.fabContainer.setVisibility((id == R.id.nav_chat || id == R.id.nav_moments) ? View.VISIBLE : View.GONE);
            
            if (id == R.id.nav_moments) {
                binding.fabAddMoment.show();
            } else {
                binding.fabAddMoment.hide();
            }

            if (id == R.id.nav_chat) {
                binding.fabAiChat.show();
                binding.fabCreateGroup.show();
            } else {
                binding.fabAiChat.hide();
                binding.fabCreateGroup.hide();
            }

            if (id == R.id.nav_chat) {
                binding.bottomNavigation.removeBadge(R.id.nav_chat);
                if (getSupportActionBar() != null) getSupportActionBar().setTitle(R.string.app_name);
            } else if (id == R.id.nav_friends) {
                if (getSupportActionBar() != null) getSupportActionBar().setTitle("Bạn bè");
            } else if (id == R.id.nav_settings) {
                if (getSupportActionBar() != null) getSupportActionBar().setTitle("Cài đặt");
            } else if (id == R.id.nav_moments) {
                if (getSupportActionBar() != null) getSupportActionBar().setTitle("Moments");
                fetchMoments();
            }
            return true;
        });

        // Khôi phục tab đã chọn nếu có (vd: khi xoay màn hình hoặc đổi theme)
        if (savedInstanceState != null) {
            int selectedTab = savedInstanceState.getInt("SELECTED_TAB", R.id.nav_chat);
            binding.bottomNavigation.setSelectedItemId(selectedTab);
        }
        setupSearchListeners();
        initFcm();
    }

    private void initFcm() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                String token = task.getResult();
                new AuthRepository().updateFcmToken(token);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // Lưu lại tab đang chọn
        outState.putInt("SELECTED_TAB", binding.bottomNavigation.getSelectedItemId());
    }

    // Lọc bạn bè khi gõ chữ
    private void setupSearchListeners() {
        binding.etSearchEmail.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (binding.layoutFriends.getVisibility() == View.VISIBLE) {
                    filterFriendsList(s.toString().trim());
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        // Nút tìm kiếm global
        binding.btnSearch.setOnClickListener(v -> {
            String query = binding.etSearchEmail.getText().toString().trim();
            if (!query.isEmpty()) {
                searchUserGlobal(query);
            } else {
                Toast.makeText(this, "Vui lòng nhập tên hoặc email", Toast.LENGTH_SHORT).show();
            }
        });

        // Nút Đăng xuất
        binding.btnLogout.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });

        // Nút đổi tên
        binding.btnEditName.setOnClickListener(v -> {
            android.widget.EditText input = new android.widget.EditText(this);
            input.setHint("Tên mới");
            input.setText(currentUserName);
            new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Đổi tên hiển thị")
                .setView(input)
                .setPositiveButton("Lưu", (dialog, which) -> {
                    String newName = input.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        FirebaseDatabase.getInstance().getReference("users").child(currentUserId).child("name").setValue(newName)
                            .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã đổi tên thành công", Toast.LENGTH_SHORT).show());
                    }
                })
                .setNegativeButton("Hủy", null)
                .show();
        });

        // Nút Chat với AI (Nút mới phía trên nút tạo nhóm)
        binding.fabAiChat.setOnClickListener(v -> {
            startActivity(new Intent(this, ChatBotActivity.class));
        });

        // Nút Tạo Nhóm
        binding.fabCreateGroup.setOnClickListener(v -> {
            startActivity(new Intent(this, CreateGroupActivity.class));
        });

        // Nút Thêm Moment
        binding.fabAddMoment.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, 2004);
        });

    }

    private void loadCurrentUserAvatar() {
        FirebaseDatabase.getInstance().getReference("users").child(currentUserId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User user = snapshot.getValue(User.class);
                        if (user != null && user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                            Glide.with(MainActivity.this).load(user.getAvatarUrl()).into(binding.ivSettingsAvatar);
                        }
                    }
                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {}
                });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == 2002 && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) {
                uploadAvatarToStorage(imageUri);
            }
        } else if (requestCode == 2004 && resultCode == RESULT_OK && data != null) {
            Uri imageUri = data.getData();
            if (imageUri != null) {
                showMomentCaptionDialog(imageUri);
            }
        }
    }

    private void uploadAvatarToStorage(Uri uri) {
        Toast.makeText(this, "Đang tải ảnh lên máy chủ ImgBB...", Toast.LENGTH_SHORT).show();
        com.example.smartchat.repositories.ImgbbRepository imgbbRepo = new com.example.smartchat.repositories.ImgbbRepository();
        imgbbRepo.uploadImage(this, uri).whenComplete((url, exception) -> {
            runOnUiThread(() -> {
                if (exception != null) {
                    Toast.makeText(MainActivity.this, "Lỗi tải ảnh lên: " + exception.getMessage(), Toast.LENGTH_LONG).show();
                } else {
                    FirebaseDatabase.getInstance().getReference("users").child(currentUserId).child("avatarUrl").setValue(url)
                            .addOnSuccessListener(aVoid -> Toast.makeText(MainActivity.this, "Cập nhật ảnh đại diện thành công!", Toast.LENGTH_SHORT).show())
                            .addOnFailureListener(e -> Toast.makeText(MainActivity.this, "Lỗi cập nhật CSDL: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                }
            });
        });
    }

    private void filterFriendsList(String query) {
        if (query.isEmpty()) {
            friendsAdapter.setUsers(friendList);
            return;
        }
        List<User> filtered = new ArrayList<>();
        String q = query.toLowerCase();
        for (User u : friendList) {
            String nickname = nicknameMap.get(u.getId());
            if ((u.getName() != null && u.getName().toLowerCase().contains(q)) ||
                (u.getEmail() != null && u.getEmail().toLowerCase().contains(q)) ||
                (nickname != null && nickname.toLowerCase().contains(q))) {
                filtered.add(u);
            }
        }
        friendsAdapter.setUsers(filtered);
    }

    private void searchUserGlobal(String query) {
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        usersRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<User> results = new ArrayList<>();
                String q = query.toLowerCase();
                for (DataSnapshot data : snapshot.getChildren()) {
                    User user = data.getValue(User.class);
                    if (user != null && !user.getId().equals(currentUserId)) {
                        boolean matchName = user.getName() != null && user.getName().toLowerCase().contains(q);
                        boolean matchEmail = user.getEmail() != null && user.getEmail().toLowerCase().contains(q);
                        if (matchName || matchEmail) {
                            results.add(user);
                        }
                    }
                }
                
                if (results.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Không tìm thấy người dùng nào", Toast.LENGTH_SHORT).show();
                } else {
                    showGlobalSearchResultsDialog(results);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showGlobalSearchResultsDialog(List<User> results) {
        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setContentView(R.layout.dialog_global_search);
        dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        androidx.recyclerview.widget.RecyclerView rv = dialog.findViewById(R.id.recyclerViewSearch);
        rv.setLayoutManager(new LinearLayoutManager(this));

        UsersAdapter adapter = new UsersAdapter(new UsersAdapter.OnUserClickListener() {
            @Override
            public void onUserClicked(User user) {
                dialog.dismiss();
                new androidx.appcompat.app.AlertDialog.Builder(MainActivity.this)
                    .setTitle("Tùy chọn")
                    .setMessage("Bạn muốn làm gì với " + user.getName() + "?")
                    .setPositiveButton("Nhắn tin", (d, which) -> {
                        startChatWithUser(user);
                    })
                    .setNeutralButton("Thêm bạn bè", (d, which) -> {
                        sendFriendRequest(user.getId());
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
            }

            @Override
            public void onUserLongClicked(User user) {}
        });
        adapter.setUsers(results);
        rv.setAdapter(adapter);

        dialog.show();
    }

    private void sendFriendRequest(String friendId) {
        DatabaseReference requestsRef = FirebaseDatabase.getInstance().getReference("friend_requests");
        FriendRequest request = new FriendRequest(currentUserId, currentUserName != null ? currentUserName : "Một người dùng", System.currentTimeMillis());
        
        requestsRef.child(friendId).child(currentUserId).setValue(request)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Đã gửi lời mời kết bạn", Toast.LENGTH_SHORT).show();
                    // Gửi thông báo push
                    new com.example.smartchat.repositories.NotificationRepository(this)
                        .sendFriendRequestNotification(friendId, currentUserName != null ? currentUserName : "Một người dùng");
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void fetchFriendRequests() {
        DatabaseReference requestsRef = FirebaseDatabase.getInstance().getReference("friend_requests").child(currentUserId);
        requestsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<FriendRequest> requests = new ArrayList<>();
                for (DataSnapshot data : snapshot.getChildren()) {
                    FriendRequest request = data.getValue(FriendRequest.class);
                    if (request != null) {
                        requests.add(request);
                    }
                }
                requestsAdapter.setRequests(requests);
                int count = requests.size();
                if (count > 0 && binding.bottomNavigation.getSelectedItemId() != R.id.nav_friends) {
                    binding.bottomNavigation.getOrCreateBadge(R.id.nav_friends).setNumber(count);
                } else {
                    binding.bottomNavigation.removeBadge(R.id.nav_friends);
                }
                
                int visibility = requests.isEmpty() ? View.GONE : View.VISIBLE;
                binding.tvRequestsHeader.setVisibility(visibility);
                binding.recyclerViewRequests.setVisibility(visibility);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void handleAcceptRequest(FriendRequest request) {
        DatabaseReference mDatabase = FirebaseDatabase.getInstance().getReference();
        Map<String, Object> updates = new HashMap<>();
        
        // Thêm vào danh sách bạn bè của cả 2
        updates.put("/friends/" + currentUserId + "/" + request.getSenderId(), true);
        updates.put("/friends/" + request.getSenderId() + "/" + currentUserId, true);
        
        // Xóa lời mời
        updates.put("/friend_requests/" + currentUserId + "/" + request.getSenderId(), null);

        mDatabase.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Đã trở thành bạn bè!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void handleDeclineRequest(FriendRequest request) {
        FirebaseDatabase.getInstance().getReference("friend_requests")
                .child(currentUserId).child(request.getSenderId()).removeValue();
    }

    private void addFriend(String friendId) {
        DatabaseReference friendsRef = FirebaseDatabase.getInstance().getReference("friends");
        friendsRef.child(currentUserId).child(friendId).setValue(true)
                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã thêm vào danh sách bạn bè", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void showDeleteChatDialog(ChatRoom chatRoom) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Xóa cuộc hội thoại")
            .setMessage("Bạn có chắc chắn muốn xóa toàn bộ cuộc hội thoại này không?")
            .setPositiveButton("Xóa", (dialog, which) -> {
                deleteChatRoom(chatRoom.getId());
            })
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void deleteChatRoom(String chatId) {
        DatabaseReference mDatabase = FirebaseDatabase.getInstance().getReference();
        Map<String, Object> updates = new HashMap<>();
        updates.put("/chats/" + chatId, null);
        updates.put("/messages/" + chatId, null);

        mDatabase.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Đã xóa cuộc hội thoại", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Lỗi khi xóa", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void startChatWithUser(User user) {
        com.example.smartchat.repositories.ChatRepository repository = new com.example.smartchat.repositories.ChatRepository(this);
        repository.createChatRoom(currentUserId, user.getId(), new com.example.smartchat.repositories.ChatRepository.OnChatRoomCreatedListener() {
            @Override
            public void onSuccess(String chatId) {
                Intent intent = new Intent(MainActivity.this, ChatActivity.class);
                intent.putExtra("CHAT_ID", chatId);
                intent.putExtra("OTHER_USER_NAME", user.getName());
                startActivity(intent);
            }

            @Override
            public void onError(Exception e) {
                Toast.makeText(MainActivity.this, "Lỗi tạo phòng chat: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void deleteFriend(String friendId) {
        DatabaseReference mDatabase = FirebaseDatabase.getInstance().getReference();
        Map<String, Object> updates = new HashMap<>();
        updates.put("/friends/" + currentUserId + "/" + friendId, null);
        updates.put("/friends/" + friendId + "/" + currentUserId, null);

        mDatabase.updateChildren(updates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Đã xóa bạn bè", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDeleteFriendDialog(User user) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Xóa bạn bè")
            .setMessage("Bạn có chắc chắn muốn xóa " + user.getName() + " khỏi danh sách bạn bè không?")
            .setPositiveButton("Xóa", (dialog, which) -> {
                deleteFriend(user.getId());
            })
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void setupRecyclerViews() {
        // Tab 1: Chats
        chatAdapter = new ChatListAdapter(currentUserId, new ChatListAdapter.OnChatClickListener() {
            @Override
            public void onChatClick(ChatRoom chatRoom) {
                Intent intent = new Intent(MainActivity.this, ChatActivity.class);
                intent.putExtra("CHAT_ID", chatRoom.getId());
                startActivity(intent);
            }

            @Override
            public void onChatLongClick(ChatRoom chatRoom) {
                showDeleteChatDialog(chatRoom);
            }
        });
        binding.recyclerViewChats.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewChats.setAdapter(chatAdapter);

        // Tab 2: Friends
        friendsAdapter = new UsersAdapter(new UsersAdapter.OnUserClickListener() {
            @Override
            public void onUserClicked(User user) {
                startChatWithUser(user);
            }

            @Override
            public void onUserLongClicked(User user) {
                showDeleteFriendDialog(user);
            }
        });
        binding.recyclerViewFriends.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewFriends.setAdapter(friendsAdapter);

        // Friend Requests
        requestsAdapter = new FriendRequestAdapter(new FriendRequestAdapter.OnRequestListener() {
            @Override
            public void onAccept(FriendRequest request) {
                handleAcceptRequest(request);
            }

            @Override
            public void onDecline(FriendRequest request) {
                handleDeclineRequest(request);
            }
        });
        binding.recyclerViewRequests.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewRequests.setAdapter(requestsAdapter);

        // Tab 4: Moments
        momentsAdapter = new MomentsAdapter();
        binding.recyclerViewMoments.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewMoments.setAdapter(momentsAdapter);
    }

    private void fetchFriends() {
        DatabaseReference friendsRef = FirebaseDatabase.getInstance().getReference("friends").child(currentUserId);
        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");

        friendsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<User> friends = new ArrayList<>();
                if (!snapshot.exists()) {
                    friendsAdapter.setUsers(friends);
                    return;
                }

                for (DataSnapshot data : snapshot.getChildren()) {
                    String friendId = data.getKey();
                    if (friendId != null) {
                        usersRef.child(friendId).addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot userSnapshot) {
                                User user = userSnapshot.getValue(User.class);
                                if (user != null) {
                                    friends.add(user);
                                    friendList = new ArrayList<>(friends);
                                    filterFriendsList(binding.etSearchEmail.getText().toString().trim());
                                }
                            }
                            @Override
                            public void onCancelled(@NonNull DatabaseError error) {}
                        });
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchChatRooms() {
        DatabaseReference chatsRef = FirebaseDatabase.getInstance().getReference("chats");
        chatsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatRoom> chatRooms = new ArrayList<>();
                nicknameMap.clear();
                int unreadChatsCount = 0;
                for (DataSnapshot data : snapshot.getChildren()) {
                    ChatRoom room = data.getValue(ChatRoom.class);
                    if (room != null && room.getParticipants() != null && room.getParticipants().containsKey(currentUserId)) {
                        chatRooms.add(room);
                        
                        // Extract nicknames for 1-1 chats to show in Friends list
                        if (!room.isGroup() && room.getNicknames() != null) {
                            for (String uid : room.getParticipants().keySet()) {
                                if (!uid.equals(currentUserId)) {
                                    String nick = room.getNicknames().get(uid);
                                    if (nick != null) nicknameMap.put(uid, nick);
                                }
                            }
                        }

                        if (room.getUnreadCounts() != null && room.getUnreadCounts().containsKey(currentUserId)) {
                            Integer count = room.getUnreadCounts().get(currentUserId);
                            if (count != null && count > 0) {
                                unreadChatsCount++;
                            }
                        }
                    }
                }
                
                chatRooms.sort((c1, c2) -> Long.compare(c2.getTimestamp(), c1.getTimestamp()));
                chatAdapter.setChats(chatRooms);
                friendsAdapter.setNicknames(nicknameMap);
                
                if (unreadChatsCount > 0 && binding.bottomNavigation.getSelectedItemId() != R.id.nav_chat) {
                    binding.bottomNavigation.getOrCreateBadge(R.id.nav_chat).setNumber(unreadChatsCount);
                } else {
                    binding.bottomNavigation.removeBadge(R.id.nav_chat);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void fetchMoments() {
        DatabaseReference momentsRef = FirebaseDatabase.getInstance().getReference("moments");
        momentsRef.orderByChild("timestamp").addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<com.example.smartchat.models.Moment> moments = new ArrayList<>();
                for (DataSnapshot d : snapshot.getChildren()) {
                    com.example.smartchat.models.Moment m = d.getValue(com.example.smartchat.models.Moment.class);
                    if (m != null) {
                        moments.add(0, m); // Mới nhất lên đầu
                    }
                }
                momentsAdapter.setMoments(moments);
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showMomentCaptionDialog(Uri imageUri) {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Thêm chú thích...");
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Chia sẻ khoảnh khắc")
            .setView(input)
            .setPositiveButton("Chia sẻ", (dialog, which) -> {
                String caption = input.getText().toString().trim();
                uploadMoment(imageUri, caption);
            })
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void uploadMoment(Uri uri, String caption) {
        Toast.makeText(this, "Đang tải lên...", Toast.LENGTH_SHORT).show();
        String momentId = FirebaseDatabase.getInstance().getReference("moments").push().getKey();
        if (momentId == null) return;
        
        com.example.smartchat.repositories.ImgbbRepository imgbbRepo = new com.example.smartchat.repositories.ImgbbRepository();
        imgbbRepo.uploadImage(this, uri).whenComplete((url, exception) -> {
            runOnUiThread(() -> {
                if (exception != null) {
                    Toast.makeText(MainActivity.this, "Lỗi tải ảnh: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                } else {
                    FirebaseDatabase.getInstance().getReference("users").child(currentUserId)
                        .addListenerForSingleValueEvent(new ValueEventListener() {
                            @Override
                            public void onDataChange(@NonNull DataSnapshot snapshot) {
                                User user = snapshot.getValue(User.class);
                                String name = user != null ? user.getName() : "Anonymous";
                                String avatar = user != null ? user.getAvatarUrl() : "";
                                
                                com.example.smartchat.models.Moment moment = new com.example.smartchat.models.Moment(
                                    momentId, currentUserId, name, avatar, url, caption, System.currentTimeMillis()
                                );
                                FirebaseDatabase.getInstance().getReference("moments").child(momentId).setValue(moment)
                                    .addOnSuccessListener(aVoid -> Toast.makeText(MainActivity.this, "Đã chia sẻ khoảnh khắc!", Toast.LENGTH_SHORT).show());
                            }
                            @Override public void onCancelled(@NonNull DatabaseError error) {}
                        });
                }
            });
        });
    }
}
