package com.example.smartchat.ui;

import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.smartchat.databinding.ActivityChatBotBinding;
import com.example.smartchat.models.Message;
import com.example.smartchat.repositories.AiRepository;

import java.util.ArrayList;
import java.util.List;

public class ChatBotActivity extends AppCompatActivity {

    private ActivityChatBotBinding binding;
    private MessageAdapter messageAdapter;
    private List<Message> messageList;
    private AiRepository aiRepository;
    private String botId = "AI_BOT";
    private String myId = "ME";
    private com.google.firebase.database.DatabaseReference botMessagesRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBotBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            binding.toolbar.setNavigationOnClickListener(v -> finish());
        }

        aiRepository = new AiRepository();
        messageList = new ArrayList<>();
        myId = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser().getUid();
        botMessagesRef = com.google.firebase.database.FirebaseDatabase.getInstance().getReference("bot_chats").child(myId);

        messageAdapter = new MessageAdapter(myId, null);
        binding.recyclerViewMessages.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerViewMessages.setAdapter(messageAdapter);

        loadMessages();

        binding.btnSend.setOnClickListener(v -> {
            String text = binding.etMessage.getText().toString().trim();
            if (!text.isEmpty()) {
                sendMessageToBot(text);
                binding.etMessage.setText("");
            }
        });
    }

    private void loadMessages() {
        botMessagesRef.orderByChild("timestamp").addChildEventListener(new com.google.firebase.database.ChildEventListener() {
            @Override
            public void onChildAdded(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {
                Message msg = snapshot.getValue(Message.class);
                if (msg != null) {
                    messageList.add(msg);
                    messageAdapter.setMessages(messageList);
                    binding.recyclerViewMessages.scrollToPosition(messageList.size() - 1);
                }
            }
            @Override public void onChildChanged(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {}
            @Override public void onChildRemoved(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {}
            @Override public void onChildMoved(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot, String previousChildName) {}
            @Override public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {}
        });

        botMessagesRef.addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
            @Override
            public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                if (!snapshot.exists()) {
                    Message welcome = new Message(botMessagesRef.push().getKey(), botId, "Xin chào! Mình là trợ lý ảo AI. Mình có thể giúp gì cho bạn hôm nay?", "text", System.currentTimeMillis());
                    botMessagesRef.child(welcome.getId()).setValue(welcome);
                }
            }
            @Override public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {}
        });
    }

    private void sendMessageToBot(String text) {
        String msgId = botMessagesRef.push().getKey();
        Message myMsg = new Message(msgId, myId, text, "text", System.currentTimeMillis());
        botMessagesRef.child(msgId).setValue(myMsg);

        Message loadingMsg = new Message("loading", botId, "Đang suy nghĩ...", "text", System.currentTimeMillis());
        messageList.add(loadingMsg);
        messageAdapter.setMessages(messageList);
        binding.recyclerViewMessages.smoothScrollToPosition(messageList.size() - 1);

        aiRepository.chatWithBot(text, new AiRepository.OnAiResponseListener() {
            @Override
            public void onSuccess(List<String> suggestions) {
                removeLoadingMessage();
                String reply = suggestions.isEmpty() ? "Xin lỗi, mình không thể trả lời lúc này." : suggestions.get(0);
                String botMsgId = botMessagesRef.push().getKey();
                Message botMsg = new Message(botMsgId, botId, reply, "text", System.currentTimeMillis());
                botMessagesRef.child(botMsgId).setValue(botMsg);
            }

            @Override
            public void onError(String error) {
                removeLoadingMessage();
                Toast.makeText(ChatBotActivity.this, "Lỗi: " + error, Toast.LENGTH_SHORT).show();
                String botMsgId = botMessagesRef.push().getKey();
                Message botMsg = new Message(botMsgId, botId, "Oops, có lỗi xảy ra kết nối với hệ thống.", "text", System.currentTimeMillis());
                botMessagesRef.child(botMsgId).setValue(botMsg);
            }
        });
    }

    private void removeLoadingMessage() {
        for (int i = 0; i < messageList.size(); i++) {
            if ("loading".equals(messageList.get(i).getId())) {
                messageList.remove(i);
                messageAdapter.setMessages(messageList);
                break;
            }
        }
    }
}
