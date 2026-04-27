package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.smartchat.databinding.ItemChatPreviewBinding;
import com.example.smartchat.models.ChatRoom;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatListAdapter extends RecyclerView.Adapter<ChatListAdapter.ChatViewHolder> {

    private List<ChatRoom> chatList = new ArrayList<>();
    private String currentUserId;
    private OnChatClickListener listener;

    public interface OnChatClickListener {
        void onChatClick(ChatRoom chatRoom);
        void onChatLongClick(ChatRoom chatRoom);
    }

    public ChatListAdapter(String currentUserId, OnChatClickListener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void setChats(List<ChatRoom> chats) {
        this.chatList = chats;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChatPreviewBinding binding = ItemChatPreviewBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ChatViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        holder.bind(chatList.get(position));
    }

    @Override
    public int getItemCount() {
        return chatList.size();
    }

    class ChatViewHolder extends RecyclerView.ViewHolder {
        private ItemChatPreviewBinding binding;

        public ChatViewHolder(ItemChatPreviewBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            binding.getRoot().setOnClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onChatClick(chatList.get(pos));
                }
            });

            binding.getRoot().setOnLongClickListener(v -> {
                int pos = getAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && listener != null) {
                    listener.onChatLongClick(chatList.get(pos));
                    return true;
                }
                return false;
            });
        }

        public void bind(ChatRoom chatRoom) {
            if (chatRoom.isGroup()) {
                binding.tvChatName.setText(chatRoom.getName() != null && !chatRoom.getName().isEmpty() ? chatRoom.getName() : "Nhóm Chat");
                if (chatRoom.getAvatarUrl() != null && !chatRoom.getAvatarUrl().isEmpty()) {
                    com.bumptech.glide.Glide.with(binding.getRoot().getContext())
                        .load(chatRoom.getAvatarUrl())
                        .placeholder(com.example.smartchat.R.drawable.ic_launcher)
                        .into(binding.ivAvatar);
                } else {
                    binding.ivAvatar.setImageResource(com.example.smartchat.R.drawable.ic_launcher);
                }
            } else {
                String otherUserId = "Unknown";
                if (chatRoom.getParticipants() != null) {
                    for (String uid : chatRoom.getParticipants().keySet()) {
                        if (!uid.equals(currentUserId)) {
                            otherUserId = uid;
                            break;
                        }
                    }
                }
                
                // Fetch full User object from Firebase
                final String finalOtherUserId = otherUserId;
                com.google.firebase.database.FirebaseDatabase.getInstance().getReference("users")
                    .child(otherUserId).addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                        @Override
                        public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                            com.example.smartchat.models.User user = snapshot.getValue(com.example.smartchat.models.User.class);
                            if (user != null) {
                                // Hiển thị biệt danh nếu có
                                if (chatRoom.getNicknames() != null && chatRoom.getNicknames().containsKey(finalOtherUserId)) {
                                    binding.tvChatName.setText(chatRoom.getNicknames().get(finalOtherUserId));
                                } else {
                                    binding.tvChatName.setText(user.getName());
                                }

                                if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                                    com.bumptech.glide.Glide.with(binding.getRoot().getContext())
                                        .load(user.getAvatarUrl())
                                        .into(binding.ivAvatar);
                                } else {
                                    binding.ivAvatar.setImageResource(com.example.smartchat.R.drawable.ic_launcher);
                                }
                            } else {
                                binding.tvChatName.setText("User " + finalOtherUserId.substring(0, 5));
                            }
                        }
                        @Override
                        public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {}
                    });
            }
            
            binding.tvLastMessage.setText(chatRoom.getLastMessage() != null && !chatRoom.getLastMessage().isEmpty() 
                    ? chatRoom.getLastMessage() : "Phòng chat mới");

            if (chatRoom.getUnreadCounts() != null && chatRoom.getUnreadCounts().containsKey(currentUserId)) {
                Integer count = chatRoom.getUnreadCounts().get(currentUserId);
                if (count != null && count > 0) {
                    binding.tvUnreadCount.setVisibility(android.view.View.VISIBLE);
                    binding.tvUnreadCount.setText(String.valueOf(count));
                } else {
                    binding.tvUnreadCount.setVisibility(android.view.View.GONE);
                }
            } else {
                binding.tvUnreadCount.setVisibility(android.view.View.GONE);
            }

            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            binding.tvTime.setText(sdf.format(new Date(chatRoom.getTimestamp())));
        }
    }
}
