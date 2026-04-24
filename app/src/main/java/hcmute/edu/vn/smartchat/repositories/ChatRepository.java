package hcmute.edu.vn.smartchat.repositories;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import hcmute.edu.vn.smartchat.firebase.FirebaseManager;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.Chat;
import hcmute.edu.vn.smartchat.models.Message;

public class ChatRepository {
    private final FirebaseManager firebaseManager = FirebaseManager.getInstance();

    public void createOrGetDirectChat(String peerUid, String peerName, RepositoryCallback<Chat> callback) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        if (currentUid == null) {
            callback.onError("Phiên đăng nhập đã hết.");
            return;
        }
        List<String> ids = new ArrayList<>();
        ids.add(currentUid);
        ids.add(peerUid);
        Collections.sort(ids);
        String chatId = "direct_" + ids.get(0) + "_" + ids.get(1);
        DatabaseReference chatRef = firebaseManager.getDatabase().child("chats").child(chatId);
        chatRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Chat chat = snapshot.getValue(Chat.class);
                if (chat != null) {
                    callback.onSuccess(chat);
                } else {
                    Chat newChat = new Chat();
                    newChat.setChatId(chatId);
                    Map<String, Boolean> participants = new HashMap<>();
                    participants.put(currentUid, true);
                    participants.put(peerUid, true);
                    newChat.setParticipants(participants);
                    newChat.setTitle(peerName);
                    newChat.setGroup(false);
                    newChat.setLastMessage("");
                    newChat.setLastTimestamp(System.currentTimeMillis());
                    newChat.setCreatedBy(currentUid);
                    saveChatForParticipants(newChat, participants.keySet(), callback);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(error.getMessage());
            }
        });
    }

    public void createGroupChat(String groupName, List<String> memberIds, RepositoryCallback<Chat> callback) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        if (currentUid == null) {
            callback.onError("Phiên đăng nhập đã hết.");
            return;
        }
        DatabaseReference chatRef = firebaseManager.getDatabase().child("chats").push();
        String chatId = chatRef.getKey();
        if (chatId == null) {
            callback.onError("Không tạo được nhóm.");
            return;
        }
        if (!memberIds.contains(currentUid)) {
            memberIds.add(currentUid);
        }
        Chat chat = new Chat();
        chat.setChatId(chatId);
        chat.setTitle(groupName);
        chat.setGroup(true);
        chat.setCreatedBy(currentUid);
        chat.setLastTimestamp(System.currentTimeMillis());
        chat.setLastMessage("Nhóm mới được tạo");
        Map<String, Boolean> participants = new HashMap<>();
        for (String memberId : memberIds) {
            participants.put(memberId, true);
        }
        chat.setParticipants(participants);
        saveChatForParticipants(chat, participants.keySet(), callback);
    }

    private void saveChatForParticipants(Chat chat, Iterable<String> participantIds,
                                         RepositoryCallback<Chat> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("/chats/" + chat.getChatId(), chat);
        for (String uid : participantIds) {
            updates.put("/userChats/" + uid + "/" + chat.getChatId(), chat);
        }
        firebaseManager.getDatabase().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(chat))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void observeUserChats(RepositoryCallback<List<Chat>> callback) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        if (currentUid == null) {
            callback.onError("Chưa đăng nhập");
            return;
        }
        firebaseManager.getDatabase().child("userChats").child(currentUid)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<Chat> chats = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            Chat chat = child.getValue(Chat.class);
                            if (chat != null) {
                                chats.add(chat);
                            }
                        }
                        chats.sort((o1, o2) -> Long.compare(o2.getLastTimestamp(), o1.getLastTimestamp()));
                        callback.onSuccess(chats);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.getMessage());
                    }
                });
    }

    public void observeMessages(String chatId, RepositoryCallback<List<Message>> callback) {
        firebaseManager.getDatabase().child("messages").child(chatId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<Message> messages = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            Message message = child.getValue(Message.class);
                            if (message != null) {
                                messages.add(message);
                            }
                        }
                        messages.sort(Comparator.comparingLong(Message::getTimestamp));
                        callback.onSuccess(messages);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.getMessage());
                    }
                });
    }

    public void sendTextMessage(Chat chat, String content, RepositoryCallback<Boolean> callback) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        if (currentUid == null) {
            callback.onError("Chưa đăng nhập");
            return;
        }
        DatabaseReference messageRef = firebaseManager.getDatabase().child("messages")
                .child(chat.getChatId()).push();
        String messageId = messageRef.getKey();
        if (messageId == null) {
            callback.onError("Không tạo được tin nhắn.");
            return;
        }
        Message message = new Message();
        message.setId(messageId);
        message.setChatId(chat.getChatId());
        message.setSenderId(currentUid);
        message.setContent(content);
        message.setType(Message.TYPE_TEXT);
        message.setTimestamp(System.currentTimeMillis());
        message.setSeen(false);
        saveMessageAndChat(chat, message, callback);
    }

    public void sendImageMessage(Chat chat, Uri imageUri, RepositoryCallback<Boolean> callback) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        if (currentUid == null) {
            callback.onError("Chưa đăng nhập");
            return;
        }
        String fileName = "chat_images/" + chat.getChatId() + "/" + System.currentTimeMillis() + ".jpg";
        firebaseManager.getStorage().child(fileName)
                .putFile(imageUri)
                .continueWithTask(task -> firebaseManager.getStorage().child(fileName).getDownloadUrl())
                .addOnSuccessListener(uri -> {
                    DatabaseReference messageRef = firebaseManager.getDatabase().child("messages")
                            .child(chat.getChatId()).push();
                    String messageId = messageRef.getKey();
                    if (messageId == null) {
                        callback.onError("Không tạo được tin nhắn ảnh.");
                        return;
                    }
                    Message message = new Message();
                    message.setId(messageId);
                    message.setChatId(chat.getChatId());
                    message.setSenderId(currentUid);
                    message.setContent("[Ảnh]");
                    message.setType(Message.TYPE_IMAGE);
                    message.setImageUrl(uri.toString());
                    message.setTimestamp(System.currentTimeMillis());
                    message.setSeen(false);
                    saveMessageAndChat(chat, message, callback);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    private void saveMessageAndChat(Chat chat, Message message, RepositoryCallback<Boolean> callback) {
        chat.setLastTimestamp(message.getTimestamp());
        chat.setLastMessage(Message.TYPE_IMAGE.equals(message.getType()) ? "[Ảnh]" : message.getContent());
        Map<String, Object> updates = new HashMap<>();
        updates.put("/messages/" + chat.getChatId() + "/" + message.getId(), message);
        updates.put("/chats/" + chat.getChatId(), chat);
        if (chat.getParticipants() != null) {
            for (String participantId : chat.getParticipants().keySet()) {
                updates.put("/userChats/" + participantId + "/" + chat.getChatId(), chat);
            }
        }
        firebaseManager.getDatabase().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(true))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void getChat(String chatId, RepositoryCallback<Chat> callback) {
        firebaseManager.getDatabase().child("chats").child(chatId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        Chat chat = snapshot.getValue(Chat.class);
                        if (chat != null) {
                            callback.onSuccess(chat);
                        } else {
                            callback.onError("Không tìm thấy cuộc trò chuyện");
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onError(error.getMessage());
                    }
                });
    }
}
