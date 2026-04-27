package com.example.smartchat.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartchat.R;
import com.example.smartchat.databinding.ActivityChatBinding;
import com.example.smartchat.models.Message;
import com.example.smartchat.repositories.AiRepository;
import com.example.smartchat.repositories.ChatRepository;
import com.example.smartchat.repositories.MediaRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

public class ChatActivity extends AppCompatActivity {

    private ActivityChatBinding binding;
    private ChatMessageAdapter chatAdapter;
    private String chatId;
    private String currentUserId;
    private String otherUserId;
    private int missedMessagesCount = 0;
    private DatabaseReference messagesRef;

    // static field used by GeminiRequest for role detection
    public static String currentUserIdStatic = "";

    // Selected AI style (default friendly)
    private String selectedStyle = "friendly";
    private boolean isGroupChat = false;
    private String otherUserNickname = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Retrieve chat id and optional title
        chatId = getIntent().getStringExtra("CHAT_ID");
        String otherUserName = getIntent().getStringExtra("OTHER_USER_NAME");
        if (chatId == null) {
            Toast.makeText(this, "Chat ID missing", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        // Không đặt title ngay ở đây để tránh bị "nháy" tên cũ khi có biệt danh
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        // Firebase auth & DB refs
        currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
        currentUserIdStatic = currentUserId; // expose for GeminiRequest
        messagesRef = FirebaseDatabase.getInstance().getReference("messages").child(chatId);

        setupRecyclerView();
        listenForMessages();
        setupSendButton();
        setupAttachButton();
        initStyleChips();
        initToolbarMenu();

        fetchMissedCountAndReset();

        binding.btnAiAsk.setOnClickListener(v -> askAiCustomReply());
        binding.btnAiSummarize.setOnClickListener(v -> summarizeChat());
        binding.btnToggleAI.setOnClickListener(v -> {
            if (binding.layoutAISuggestions.getVisibility() == View.VISIBLE) {
                binding.layoutAISuggestions.setVisibility(View.GONE);
            } else {
                binding.layoutAISuggestions.setVisibility(View.VISIBLE);
            }
        });
    }

    private void fetchMissedCountAndReset() {
        if (chatId == null || currentUserId == null) return;
        DatabaseReference unreadRef = FirebaseDatabase.getInstance().getReference("chats").child(chatId)
                .child("unreadCounts").child(currentUserId);
        unreadRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Integer count = snapshot.getValue(Integer.class);
                if (count != null) missedMessagesCount = count;
                resetUnreadCount();
            }
            @Override public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void resetUnreadCount() {
        if (chatId != null && currentUserId != null) {
            FirebaseDatabase.getInstance().getReference("chats").child(chatId).child("unreadCounts").child(currentUserId).setValue(0);
        }
    }

    private void setupRecyclerView() {
        chatAdapter = new ChatMessageAdapter(currentUserId, this::handleMessageLongClick);
        chatAdapter.setOnReactionClickListener(this::showReactionListDialog);
        chatAdapter.setOnImageClickListener(this::showZoomedImage);
        binding.recyclerViewMessages.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewMessages.setAdapter(chatAdapter);
    }

    private void showZoomedImage(String imageUrl) {
        android.app.Dialog dialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.setContentView(R.layout.dialog_image_preview);
        android.widget.ImageView iv = dialog.findViewById(R.id.ivFullImage);
        com.bumptech.glide.Glide.with(this).load(imageUrl).into(iv);
        iv.setOnClickListener(v -> dialog.dismiss());
        dialog.show();
    }

    private boolean hasFetchedReceiverAvatar = false;

    /** Listen to realtime messages and trigger AI smart-reply on incoming messages */
    private void listenForMessages() {
        messagesRef.orderByChild("timestamp").addChildEventListener(new ChildEventListener() {
            @Override public void onChildAdded(@NonNull DataSnapshot snapshot, String previousChildName) {
                Message msg = snapshot.getValue(Message.class);
                if (msg != null) {
                    if (msg.getDeletedFor() != null && msg.getDeletedFor().containsKey(currentUserId) && Boolean.TRUE.equals(msg.getDeletedFor().get(currentUserId))) {
                        return; // Skip deleted message
                    }
                    chatAdapter.addMessage(msg);
                    binding.recyclerViewMessages.scrollToPosition(chatAdapter.getItemCount() - 1);
                    // If the new message is from the other side, request AI suggestions
                    if (!msg.getSenderId().equals(currentUserId)) {
                        resetUnreadCount();
                        requestSmartReply();
                        
                        if (!hasFetchedReceiverAvatar) {
                            hasFetchedReceiverAvatar = true;
                            FirebaseDatabase.getInstance().getReference("users").child(msg.getSenderId())
                                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot s) {
                                        com.example.smartchat.models.User u = s.getValue(com.example.smartchat.models.User.class);
                                        if (u != null && u.getAvatarUrl() != null) {
                                            chatAdapter.setReceiverAvatarUrl(u.getAvatarUrl());
                                        }
                                    }
                                    @Override
                                    public void onCancelled(@NonNull DatabaseError e) {}
                                });
                        }
                    }
                }
            }
            @Override public void onChildChanged(@NonNull DataSnapshot snapshot, String previousChildName) {
                Message msg = snapshot.getValue(Message.class);
                if (msg != null) {
                    if (msg.getDeletedFor() != null && msg.getDeletedFor().containsKey(currentUserId) && Boolean.TRUE.equals(msg.getDeletedFor().get(currentUserId))) {
                        chatAdapter.removeMessageById(msg.getId());
                    } else {
                        chatAdapter.updateMessage(msg);
                    }
                }
            }
            @Override public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                Message msg = snapshot.getValue(Message.class);
                if (msg != null) chatAdapter.removeMessageById(msg.getId());
            }
            @Override public void onChildMoved(@NonNull DataSnapshot snapshot, String previousChildName) {}
            @Override public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(ChatActivity.this, "Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupSendButton() {
        binding.btnSend.setOnClickListener(v -> {
            String text = binding.etMessage.getText().toString().trim();
            if (text.isEmpty()) return;
            binding.etMessage.setText("");
            new com.example.smartchat.repositories.ChatRepository(this).sendMessage(chatId, currentUserId, text, null);
        });
    }

    private void setupAttachButton() {
        binding.btnAttach.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_PICK);
            pick.setType("image/*");
            startActivityForResult(pick, 1001);
        });
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode == RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (requestCode == 1001 && uri != null) {
                uploadImageMessage(uri);
            } else if (requestCode == 2003 && uri != null) {
                uploadGroupAvatar(uri);
            }
        }
    }

    /** Upload image via MediaRepository (compress + store) */
    private void uploadImageMessage(Uri uri) {
        MediaRepository repo = new MediaRepository();
        repo.uploadImage(this, chatId, uri)
                .thenAccept(downloadUri -> {
                    new ChatRepository(this).sendMessage(chatId, currentUserId, "", downloadUri.toString());
                })
                .exceptionally(e -> {
                    runOnUiThread(() -> Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    return null;
                });
    }

    // ------------------- AI SMART REPLY -------------------
    private void requestSmartReply() {
        List<Message> recent = chatAdapter.getLastMessages(5);
        if (recent.isEmpty()) return;
        String incomingMessage = recent.get(recent.size() - 1).getContent();
        new AiRepository().getSmartReplies(incomingMessage, selectedStyle, new AiRepository.OnAiResponseListener() {
            @Override
            public void onSuccess(List<String> suggestions) {
                showSmartSuggestions(suggestions);
            }
            @Override
            public void onError(String error) {
                Toast.makeText(ChatActivity.this, "Smart Reply failed: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showSmartSuggestions(List<String> suggestions) {
        binding.layoutAISuggestions.setVisibility(View.VISIBLE);
        binding.chipGroupSuggestions.removeAllViews();
        for (String s : suggestions) {
            com.google.android.material.chip.Chip chip = new com.google.android.material.chip.Chip(this);
            chip.setText(s);
            chip.setOnClickListener(v -> binding.etMessage.setText(s));
            binding.chipGroupSuggestions.addView(chip);
        }
    }

    private void askAiCustomReply() {
        String prompt = binding.etAiPrompt.getText().toString().trim();
        if (prompt.isEmpty()) return;

        binding.pbAILoading.setVisibility(View.VISIBLE);
        binding.etAiPrompt.setText("");

        // Get context from last 10 messages
        List<Message> recent = chatAdapter.getLastMessages(10);
        StringBuilder sb = new StringBuilder();
        for (Message m : recent) {
            sb.append(m.getSenderId().equals(currentUserId) ? "Me: " : "Partner: ").append(m.getContent()).append("\n");
        }

        new AiRepository().getCustomSuggestions(sb.toString(), prompt, new AiRepository.OnAiResponseListener() {
            @Override
            public void onSuccess(List<String> suggestions) {
                binding.pbAILoading.setVisibility(View.GONE);
                showSmartSuggestions(suggestions);
            }

            @Override
            public void onError(String error) {
                binding.pbAILoading.setVisibility(View.GONE);
                Toast.makeText(ChatActivity.this, "AI Error: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ------------------- SUMMARY -------------------
    private void summarizeChat() {
        int count = missedMessagesCount > 0 ? missedMessagesCount : 20; 
        
        messagesRef.orderByChild("timestamp").limitToLast(count)
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override public void onDataChange(@NonNull DataSnapshot snap) {
                        java.util.List<Message> messageList = new java.util.ArrayList<>();
                        java.util.Set<String> userIds = new java.util.HashSet<>();
                        for (DataSnapshot d : snap.getChildren()) {
                            Message m = d.getValue(Message.class);
                            if (m != null && !"image".equals(m.getType())) {
                                messageList.add(m);
                                userIds.add(m.getSenderId());
                            }
                        }
                        
                        if (messageList.isEmpty()) {
                            Toast.makeText(ChatActivity.this, "Không có tin nhắn văn bản mới để tóm tắt", Toast.LENGTH_SHORT).show();
                            return;
                        }

                        // Fetch names for all users
                        java.util.Map<String, String> nameMap = new java.util.HashMap<>();
                        java.util.concurrent.atomic.AtomicInteger fetchedCount = new java.util.concurrent.atomic.AtomicInteger(0);
                        int totalUsers = userIds.size();

                        for (String uid : userIds) {
                            if (uid.equals(currentUserId)) {
                                nameMap.put(uid, "Tôi");
                                if (fetchedCount.incrementAndGet() == totalUsers) {
                                    sendSummaryRequestWithNames(messageList, nameMap);
                                }
                                continue;
                            }
                            
                            FirebaseDatabase.getInstance().getReference("users").child(uid).child("name")
                                    .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                                        @Override
                                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                                            String name = snapshot.getValue(String.class);
                                            nameMap.put(uid, name != null ? name : "Người dùng");
                                            if (fetchedCount.incrementAndGet() == totalUsers) {
                                                sendSummaryRequestWithNames(messageList, nameMap);
                                            }
                                        }
                                        @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                                            if (fetchedCount.incrementAndGet() == totalUsers) {
                                                sendSummaryRequestWithNames(messageList, nameMap);
                                            }
                                        }
                                    });
                        }
                    }
                    @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
                });
    }

    private void sendSummaryRequestWithNames(java.util.List<Message> messages, java.util.Map<String, String> nameMap) {
        StringBuilder sb = new StringBuilder();
        for (Message m : messages) {
            String name = nameMap.get(m.getSenderId());
            sb.append(name).append(": ").append(m.getContent()).append("\n");
        }
        
        String prompt = "Dưới đây là danh sách các tin nhắn mới mà người dùng chưa đọc trong cuộc hội thoại này. " +
                "Hãy tóm tắt nội dung chính một cách chi tiết, nêu rõ ai đã nói gì và có những ý kiến hay quyết định quan trọng nào không:\n\n" +
                sb.toString();

        new AiRepository().summarizeConversation(prompt, new AiRepository.OnAiResponseListener() {
            @Override
            public void onSuccess(java.util.List<String> suggestions) {
                if (!suggestions.isEmpty()) {
                    new AlertDialog.Builder(ChatActivity.this)
                            .setTitle(missedMessagesCount > 0 ? "Tóm tắt tin nhắn nhỡ" : "Tóm tắt gần đây")
                            .setMessage(suggestions.get(0))
                            .setPositiveButton("OK", null)
                            .show();
                }
            }
            @Override
            public void onError(String error) {
                Toast.makeText(ChatActivity.this, "Lỗi tóm tắt: " + error, Toast.LENGTH_SHORT).show();
            }
        });
    }

    // ------------------- TRANSLATE -------------------
    private void translateChat() {
        showLanguageSelectionDialog(null);
    }

    private void showLanguageSelectionDialog(Message messageToTranslate) {
        String[] allLanguages = {
                "Tiếng Việt", "Tiếng Anh", "Tiếng Ả Rập", "Tiếng Ba Lan", "Tiếng Bồ Đào Nha",
                "Tiếng Đan Mạch", "Tiếng Đức", "Tiếng Hà Lan", "Tiếng Hàn", "Tiếng Hindi",
                "Tiếng Hungary", "Tiếng Hy Lạp", "Tiếng Indonesia", "Tiếng Ý", "Tiếng Mã Lai",
                "Tiếng Nga", "Tiếng Nhật", "Tiếng Phần Lan", "Tiếng Pháp", "Tiếng Philippines",
                "Tiếng Rumani", "Tiếng Séc", "Tiếng Tây Ban Nha", "Tiếng Thái", "Tiếng Thổ Nhĩ Kỳ",
                "Tiếng Thụy Điển", "Tiếng Trung (Giản thể)", "Tiếng Trung (Phồn thể)"
        };

        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setContentView(R.layout.dialog_searchable_list);
        dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT);

        android.widget.EditText etSearch = dialog.findViewById(R.id.etSearch);
        android.widget.ListView listView = dialog.findViewById(R.id.listView);

        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_list_item_1, new ArrayList<>(java.util.Arrays.asList(allLanguages)));
        listView.setAdapter(adapter);

        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        listView.setOnItemClickListener((parent, view, position, id) -> {
            String target = adapter.getItem(position);
            dialog.dismiss();

            String textToTranslate = "";
            if (messageToTranslate != null) {
                textToTranslate = messageToTranslate.getContent();
            } else {
                List<Message> all = chatAdapter.getAllMessages();
                StringBuilder sb = new StringBuilder();
                for (Message m : all) {
                    if (!"image".equals(m.getType())) {
                        sb.append(m.getContent()).append('\n');
                    }
                }
                textToTranslate = sb.toString();
            }

            if (textToTranslate.trim().isEmpty()) {
                Toast.makeText(this, "Không có nội dung để dịch", Toast.LENGTH_SHORT).show();
                return;
            }

            Toast.makeText(this, "Đang dịch sang " + target + "...", Toast.LENGTH_SHORT).show();
            new AiRepository().translateMessage(textToTranslate, target, new AiRepository.OnAiResponseListener() {
                @Override
                public void onSuccess(List<String> suggestions) {
                    if (!suggestions.isEmpty()) {
                        new AlertDialog.Builder(ChatActivity.this)
                                .setTitle("Bản dịch (" + target + ")")
                                .setMessage(suggestions.get(0))
                                .setPositiveButton("Đóng", null)
                                .show();
                    }
                }

                @Override
                public void onError(String error) {
                    Toast.makeText(ChatActivity.this, "Lỗi dịch: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        });

        dialog.show();
    }

    // ------------------- SINGLE MESSAGE ACTIONS -------------------
    private void handleMessageLongClick(Message message) {
        String[] options = {"Bày tỏ cảm xúc", "Dịch tin nhắn", "Xóa tin nhắn"};
        new AlertDialog.Builder(this)
                .setTitle("Tùy chọn")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        reactToMessage(message);
                    } else if (which == 1) {
                        translateSingleMessage(message);
                    } else if (which == 2) {
                        deleteSingleMessage(message);
                    }
                })
                .show();
    }

    private void reactToMessage(Message message) {
        String[] emojis = {"👍", "❤️", "😂", "😮", "😢", "😡", "Bỏ cảm xúc"};
        new AlertDialog.Builder(this)
                .setTitle("Bày tỏ cảm xúc")
                .setItems(emojis, (dialog, which) -> {
                    if (which == 6) { // Bỏ cảm xúc
                        messagesRef.child(message.getId()).child("reactions").child(currentUserId).removeValue();
                    } else {
                        messagesRef.child(message.getId()).child("reactions").child(currentUserId).setValue(emojis[which]);
                    }
                })
                .show();
    }

    private void translateSingleMessage(Message message) {
        if ("image".equals(message.getType())) {
            Toast.makeText(this, "Không thể dịch hình ảnh", Toast.LENGTH_SHORT).show();
            return;
        }
        showLanguageSelectionDialog(message);
    }

    private void showReactionListDialog(Message msg) {
        if (msg.getReactions() == null || msg.getReactions().isEmpty()) return;

        java.util.Map<String, String> reactions = msg.getReactions();
        String[] items = new String[reactions.size()];
        int[] count = {0};

        DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
        
        for (java.util.Map.Entry<String, String> entry : reactions.entrySet()) {
            final int index = count[0]++;
            String userId = entry.getKey();
            String emoji = entry.getValue();

            usersRef.child(userId).addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    com.example.smartchat.models.User user = snapshot.getValue(com.example.smartchat.models.User.class);
                    String name = (user != null && user.getName() != null) ? user.getName() : "Người dùng";
                    items[index] = emoji + " " + name;
                    
                    boolean allFetched = true;
                    for (String item : items) {
                        if (item == null) {
                            allFetched = false;
                            break;
                        }
                    }
                    if (allFetched) {
                        new AlertDialog.Builder(ChatActivity.this)
                            .setTitle("Cảm xúc")
                            .setItems(items, null)
                            .setPositiveButton("Đóng", null)
                            .show();
                    }
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    private void deleteSingleMessage(Message message) {
        if (!message.getSenderId().equals(currentUserId)) {
            // Delete for me
            new AlertDialog.Builder(this)
                    .setTitle("Xóa tin nhắn")
                    .setMessage("Bạn muốn xóa tin nhắn này ở phía bạn?")
                    .setPositiveButton("Xóa", (dialog, which) -> {
                        messagesRef.child(message.getId()).child("deletedFor").child(currentUserId).setValue(true)
                                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã xóa ở phía bạn", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        } else {
            // Delete for everyone
            new AlertDialog.Builder(this)
                    .setTitle("Thu hồi tin nhắn")
                    .setMessage("Bạn có chắc chắn muốn thu hồi tin nhắn này với mọi người?")
                    .setPositiveButton("Thu hồi", (dialog, which) -> {
                        messagesRef.child(message.getId()).removeValue()
                                .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã thu hồi", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Hủy", null)
                    .show();
        }
    }

    // ------------------- STYLE CHIPS -------------------
    private void initStyleChips() {
        binding.chipGroupStyles.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chipFriendly) selectedStyle = "friendly";
            else if (checkedId == R.id.chipProfessional) selectedStyle = "formal";
            else if (checkedId == R.id.chipFunny) selectedStyle = "funny";
            else if (checkedId == R.id.chipShort) selectedStyle = "short";
            
            // Yêu cầu AI tạo lại gợi ý với phong cách mới
            requestSmartReply();
        });
    }

    // ------------------- TOOLBAR MENU -------------------
    private void initToolbarMenu() {
        binding.toolbar.inflateMenu(R.menu.menu_chat);
        
        FirebaseDatabase.getInstance().getReference("chats").child(chatId).addValueEventListener(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                com.example.smartchat.models.ChatRoom room = snapshot.getValue(com.example.smartchat.models.ChatRoom.class);
                if (room != null) {
                    isGroupChat = room.isGroup();
                    
                    if (!room.isGroup()) {
                        String localOtherUserId = "Unknown";
                        if (room.getParticipants() != null) {
                            for (String uid : room.getParticipants().keySet()) {
                                if (!uid.equals(currentUserId)) {
                                    localOtherUserId = uid;
                                    break;
                                }
                            }
                        }
                        otherUserId = localOtherUserId;
                        
                        // Kiểm tra biệt danh
                        if (room.getNicknames() != null && room.getNicknames().containsKey(otherUserId)) {
                            otherUserNickname = room.getNicknames().get(otherUserId);
                            binding.toolbar.setTitle(otherUserNickname);
                        } else {
                            otherUserNickname = null;
                            // Chỉ lấy tên thật nếu chưa có biệt danh
                            FirebaseDatabase.getInstance().getReference("users").child(otherUserId).child("name")
                                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                                    @Override public void onDataChange(@NonNull DataSnapshot s) {
                                        String realName = s.getValue(String.class);
                                        // Kiểm tra lại lần nữa để tránh ghi đè nếu biệt danh vừa được đặt
                                        if (realName != null && otherUserNickname == null) {
                                            binding.toolbar.setTitle(realName);
                                        }
                                    }
                                    @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError e) {}
                                });
                        }
                    } else {
                        binding.toolbar.setTitle(room.getName() != null && !room.getName().isEmpty() ? room.getName() : "Nhóm Chat");
                    }
                }
            }
            @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
        });

        binding.toolbar.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_summarize) { summarizeChat(); return true; }
            if (id == R.id.action_translate) { translateChat(); return true; }
            if (id == R.id.action_group_settings) { showChatSettings(); return true; }
            return false;
        });
    }

    // ------------------- CHAT SETTINGS -------------------
    private void showChatSettings() {
        if (isGroupChat) {
            String[] options = {"Xem thành viên", "Thêm thành viên", "Đổi tên nhóm", "Đổi ảnh nhóm", "Kho ảnh đã gửi"};
            new AlertDialog.Builder(this)
                .setTitle("Cài đặt nhóm")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showGroupMembersDialog();
                    else if (which == 1) showAddMemberDialog();
                    else if (which == 2) showRenameGroupDialog();
                    else if (which == 3) changeGroupAvatar();
                    else if (which == 4) showMediaGallery();
                })
                .show();
        } else {
            String[] options = {"Đặt biệt danh", "Kho ảnh đã gửi"};
            new AlertDialog.Builder(this)
                .setTitle("Cài đặt trò chuyện")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) showNicknameDialog();
                    else if (which == 1) showMediaGallery();
                })
                .show();
        }
    }

    private void showNicknameDialog() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Nhập biệt danh...");
        if (otherUserNickname != null) input.setText(otherUserNickname);
        
        new AlertDialog.Builder(this)
            .setTitle("Đặt biệt danh")
            .setView(input)
            .setPositiveButton("Lưu", (dialog, which) -> {
                String nickname = input.getText().toString().trim();
                FirebaseDatabase.getInstance().getReference("chats").child(chatId)
                    .child("nicknames").child(otherUserId).setValue(nickname)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Đã cập nhật biệt danh", Toast.LENGTH_SHORT).show();
                        // Title will auto-update because of ValueEventListener in initToolbarMenu
                    });
            })
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void showMediaGallery() {
        messagesRef.orderByChild("type").equalTo("image").addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                java.util.List<String> imageUrls = new java.util.ArrayList<>();
                for (DataSnapshot d : snapshot.getChildren()) {
                    Message m = d.getValue(Message.class);
                    if (m != null && m.getContent() != null) {
                        imageUrls.add(m.getContent());
                    }
                }
                if (imageUrls.isEmpty()) {
                    Toast.makeText(ChatActivity.this, "Không có ảnh nào trong cuộc hội thoại", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                // Show in a simple grid alert dialog
                android.widget.GridView gridView = new android.widget.GridView(ChatActivity.this);
                gridView.setNumColumns(3);
                gridView.setPadding(16, 16, 16, 16);
                
                android.widget.BaseAdapter adapter = new android.widget.BaseAdapter() {
                    @Override public int getCount() { return imageUrls.size(); }
                    @Override public Object getItem(int position) { return imageUrls.get(position); }
                    @Override public long getItemId(int position) { return position; }
                    @Override public android.view.View getView(int position, android.view.View convertView, android.view.ViewGroup parent) {
                        android.widget.ImageView iv = new android.widget.ImageView(ChatActivity.this);
                        iv.setLayoutParams(new android.widget.GridView.LayoutParams(300, 300));
                        iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
                        iv.setPadding(4, 4, 4, 4);
                        com.bumptech.glide.Glide.with(ChatActivity.this).load(imageUrls.get(position)).into(iv);
                        return iv;
                    }
                };
                gridView.setAdapter(adapter);
                gridView.setOnItemClickListener((parent1, view, position, id1) -> {
                    showZoomedImage(imageUrls.get(position));
                });
                
                new AlertDialog.Builder(ChatActivity.this)
                    .setTitle("Kho ảnh đã gửi")
                    .setView(gridView)
                    .setPositiveButton("Đóng", null)
                    .show();
            }
            @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
        });
    }

    private void changeGroupAvatar() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, 2003);
    }

    private void uploadGroupAvatar(Uri uri) {
        new MediaRepository().uploadImage(this, "group_avatars", uri).thenAccept(downloadUri -> {
            FirebaseDatabase.getInstance().getReference("chats").child(chatId).child("avatarUrl").setValue(downloadUri.toString())
                .addOnSuccessListener(aVoid -> Toast.makeText(ChatActivity.this, "Đã đổi ảnh nhóm", Toast.LENGTH_SHORT).show());
        }).exceptionally(e -> {
            runOnUiThread(() -> Toast.makeText(this, "Upload failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            return null;
        });
    }

    private void showRenameGroupDialog() {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint("Tên nhóm mới");
        new AlertDialog.Builder(this)
            .setTitle("Đổi tên nhóm")
            .setView(input)
            .setPositiveButton("Lưu", (dialog, which) -> {
                String newName = input.getText().toString().trim();
                if (!newName.isEmpty()) {
                    FirebaseDatabase.getInstance().getReference("chats").child(chatId).child("name").setValue(newName)
                        .addOnSuccessListener(aVoid -> Toast.makeText(this, "Đã đổi tên nhóm", Toast.LENGTH_SHORT).show());
                }
            })
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void showAddMemberDialog() {
        FirebaseDatabase.getInstance().getReference("chats").child(chatId).child("participants")
            .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                @Override public void onDataChange(@NonNull DataSnapshot snapParticipants) {
                    List<String> currentMembers = new ArrayList<>();
                    for (DataSnapshot d : snapParticipants.getChildren()) currentMembers.add(d.getKey());
                    
                    FirebaseDatabase.getInstance().getReference("friends").child(currentUserId)
                        .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                            @Override public void onDataChange(@NonNull DataSnapshot snapFriends) {
                                List<String> friendIds = new ArrayList<>();
                                for (DataSnapshot d : snapFriends.getChildren()) {
                                    if (!currentMembers.contains(d.getKey())) friendIds.add(d.getKey());
                                }
                                
                                if (friendIds.isEmpty()) {
                                    Toast.makeText(ChatActivity.this, "Không có bạn bè nào để thêm", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                
                                String[] names = new String[friendIds.size()];
                                boolean[] checked = new boolean[friendIds.size()];
                                DatabaseReference usersRef = FirebaseDatabase.getInstance().getReference("users");
                                int[] count = {0};
                                
                                for (int i = 0; i < friendIds.size(); i++) {
                                    final int index = i;
                                    usersRef.child(friendIds.get(i)).addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                                        @Override public void onDataChange(@NonNull DataSnapshot s) {
                                            com.example.smartchat.models.User u = s.getValue(com.example.smartchat.models.User.class);
                                            names[index] = (u != null && u.getName() != null) ? u.getName() : "Người dùng";
                                            count[0]++;
                                            if (count[0] == friendIds.size()) {
                                                new AlertDialog.Builder(ChatActivity.this)
                                                    .setTitle("Thêm thành viên")
                                                    .setMultiChoiceItems(names, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                                                    .setPositiveButton("Thêm", (dialog, which) -> {
                                                        for (int j = 0; j < checked.length; j++) {
                                                            if (checked[j]) {
                                                                FirebaseDatabase.getInstance().getReference("chats").child(chatId).child("participants").child(friendIds.get(j)).setValue(true);
                                                            }
                                                        }
                                                        Toast.makeText(ChatActivity.this, "Đã thêm thành viên", Toast.LENGTH_SHORT).show();
                                                    })
                                                    .setNegativeButton("Hủy", null)
                                                    .show();
                                            }
                                        }
                                        @Override public void onCancelled(@NonNull DatabaseError e) {}
                                    });
                                }
                            }
                            @Override public void onCancelled(@NonNull DatabaseError e) {}
                        });
                }
                @Override public void onCancelled(@NonNull DatabaseError e) {}
            });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

    private void showGroupMembersDialog() {
        FirebaseDatabase.getInstance().getReference("chats").child(chatId).child("participants")
            .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    java.util.List<String> memberIds = new java.util.ArrayList<>();
                    for (DataSnapshot d : snapshot.getChildren()) {
                        memberIds.add(d.getKey());
                    }
                    fetchAndShowMembers(memberIds);
                }
                @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
            });
    }

    private void fetchAndShowMembers(java.util.List<String> memberIds) {
        // Fetch current friends list first
        FirebaseDatabase.getInstance().getReference("friends").child(currentUserId)
            .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot friendSnap) {
                    java.util.Set<String> friendSet = new java.util.HashSet<>();
                    for (DataSnapshot d : friendSnap.getChildren()) friendSet.add(d.getKey());

                    java.util.List<com.example.smartchat.models.User> members = new java.util.ArrayList<>();
                    java.util.concurrent.atomic.AtomicInteger count = new java.util.concurrent.atomic.AtomicInteger(0);
                    
                    for (String uid : memberIds) {
                        FirebaseDatabase.getInstance().getReference("users").child(uid)
                            .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                                @Override
                                public void onDataChange(@NonNull DataSnapshot userSnap) {
                                    com.example.smartchat.models.User u = userSnap.getValue(com.example.smartchat.models.User.class);
                                    if (u != null) members.add(u);
                                    if (count.incrementAndGet() == memberIds.size()) {
                                        showMembersListDialog(members, friendSet);
                                    }
                                }
                                @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                                    if (count.incrementAndGet() == memberIds.size()) showMembersListDialog(members, friendSet);
                                }
                            });
                    }
                }
                @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
            });
    }

    private void showMembersListDialog(java.util.List<com.example.smartchat.models.User> members, java.util.Set<String> friendSet) {
        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setTitle("Thành viên nhóm");
        
        android.widget.ListView listView = new android.widget.ListView(this);
        android.widget.ArrayAdapter<com.example.smartchat.models.User> adapter = new android.widget.ArrayAdapter<com.example.smartchat.models.User>(this, 0, members) {
            @NonNull
            @Override
            public android.view.View getView(int position, android.view.View convertView, @NonNull android.view.ViewGroup parent) {
                if (convertView == null) {
                    convertView = android.view.LayoutInflater.from(getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
                }
                com.example.smartchat.models.User u = getItem(position);
                android.widget.TextView tv1 = convertView.findViewById(android.R.id.text1);
                android.widget.TextView tv2 = convertView.findViewById(android.R.id.text2);
                
                if (u != null) {
                    String status = u.getId().equals(currentUserId) ? " (Tôi)" : (friendSet.contains(u.getId()) ? " (Bạn bè)" : " (Nhấn để thêm bạn)");
                    tv1.setText(u.getName() + status);
                    tv2.setText(u.getEmail());
                    
                    convertView.setOnClickListener(v -> {
                        if (!u.getId().equals(currentUserId) && !friendSet.contains(u.getId())) {
                            sendFriendRequest(u.getId());
                            dialog.dismiss();
                        }
                    });
                }
                return convertView;
            }
        };
        listView.setAdapter(adapter);
        dialog.setContentView(listView);
        dialog.show();
    }

    private void sendFriendRequest(String friendId) {
        // Fetch current user name first to include in request
        FirebaseDatabase.getInstance().getReference("users").child(currentUserId).child("name")
            .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String myName = snapshot.getValue(String.class);
                    com.example.smartchat.models.FriendRequest request = new com.example.smartchat.models.FriendRequest(
                        currentUserId, myName != null ? myName : "Một người dùng", System.currentTimeMillis()
                    );
                    FirebaseDatabase.getInstance().getReference("friend_requests").child(friendId).child(currentUserId).setValue(request)
                        .addOnSuccessListener(aVoid -> Toast.makeText(ChatActivity.this, "Đã gửi lời mời kết bạn", Toast.LENGTH_SHORT).show());
                }
                @Override public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {}
            });
    }
}
