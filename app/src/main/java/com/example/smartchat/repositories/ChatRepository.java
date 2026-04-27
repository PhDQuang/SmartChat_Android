package com.example.smartchat.repositories;

import androidx.annotation.NonNull;
import com.example.smartchat.models.ChatRoom;
import com.example.smartchat.models.Message;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import android.content.Context;

public class ChatRepository {
    private DatabaseReference mDatabase;
    private NotificationRepository notificationRepository;
    private Context context;

    public ChatRepository(Context context) {
        this.context = context;
        mDatabase = FirebaseDatabase.getInstance().getReference();
        notificationRepository = new NotificationRepository(context);
    }

    public void sendMessage(String chatId, String senderId, String text, String imageUrl) {
        String messageId = mDatabase.child("messages").child(chatId).push().getKey();
        if (messageId == null) return;

        long timestamp = System.currentTimeMillis();
        String content = (imageUrl != null && !imageUrl.isEmpty()) ? imageUrl : text;
        String type = (imageUrl != null && !imageUrl.isEmpty()) ? "image" : "text";
        Message message = new Message(messageId, senderId, content, type, timestamp);

        mDatabase.child("chats").child(chatId).child("participants").addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Map<String, Object> childUpdates = new HashMap<>();
                childUpdates.put("/messages/" + chatId + "/" + messageId, message);
                childUpdates.put("/chats/" + chatId + "/lastMessage", text.isEmpty() ? "Hình ảnh" : text);
                childUpdates.put("/chats/" + chatId + "/timestamp", timestamp);

                if (snapshot.exists()) {
                    for (DataSnapshot participant : snapshot.getChildren()) {
                        String uid = participant.getKey();
                        if (uid != null && !uid.equals(senderId)) {
                            childUpdates.put("/chats/" + chatId + "/unreadCounts/" + uid, com.google.firebase.database.ServerValue.increment(1));
                            
                            // Send push notification
                            mDatabase.child("users").child(senderId).child("name").get().addOnSuccessListener(nameSnap -> {
                                String senderName = nameSnap.getValue(String.class);
                                notificationRepository.sendNewMessageNotification(uid, senderName != null ? senderName : "Ai đó", text.isEmpty() ? "Hình ảnh" : text, chatId);
                            });
                        }
                    }
                } else if (chatId.contains("_")) {
                    // Fallback for old chats
                    String[] uids = chatId.split("_");
                    if (uids.length == 2) {
                        childUpdates.put("/chats/" + chatId + "/participants/" + uids[0], true);
                        childUpdates.put("/chats/" + chatId + "/participants/" + uids[1], true);
                        childUpdates.put("/chats/" + chatId + "/id", chatId);
                        String receiverId = uids[0].equals(senderId) ? uids[1] : uids[0];
                        childUpdates.put("/chats/" + chatId + "/unreadCounts/" + receiverId, com.google.firebase.database.ServerValue.increment(1));
                        
                        // Send push notification
                        mDatabase.child("users").child(senderId).child("name").get().addOnSuccessListener(nameSnap -> {
                            String senderName = nameSnap.getValue(String.class);
                            notificationRepository.sendNewMessageNotification(receiverId, senderName != null ? senderName : "Ai đó", text.isEmpty() ? "Hình ảnh" : text, chatId);
                        });
                    }
                }

                mDatabase.updateChildren(childUpdates);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    public void createChatRoom(String user1Id, String user2Id, final OnChatRoomCreatedListener listener) {
        String chatId = user1Id.compareTo(user2Id) < 0 ? user1Id + "_" + user2Id : user2Id + "_" + user1Id;
        
        mDatabase.child("chats").child(chatId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    // Chat already exists, just return the ID
                    listener.onSuccess(chatId);
                } else {
                    // Create new chat room
                    Map<String, Boolean> participants = new HashMap<>();
                    participants.put(user1Id, true);
                    participants.put(user2Id, true);
                    ChatRoom chatRoom = new ChatRoom(chatId, participants, "", System.currentTimeMillis());
                    mDatabase.child("chats").child(chatId).setValue(chatRoom)
                            .addOnSuccessListener(aVoid -> listener.onSuccess(chatId))
                            .addOnFailureListener(listener::onError);
                }
            }
            @Override public void onCancelled(@NonNull DatabaseError error) { listener.onError(error.toException()); }
        });
    }

    public interface OnChatRoomCreatedListener {
        void onSuccess(String chatId);
        void onError(Exception e);
    }
}
