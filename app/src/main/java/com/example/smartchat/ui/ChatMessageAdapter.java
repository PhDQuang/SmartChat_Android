package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.smartchat.R;
import com.example.smartchat.models.Message;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_SENT = 0;
    private static final int VIEW_TYPE_RECEIVED = 1;

    private final String currentUserId;
    private String receiverAvatarUrl;
    private final List<Message> messages = new ArrayList<>();
    private final OnMessageLongClickListener longClickListener;
    private OnImageClickListener imageClickListener;

    public interface OnMessageLongClickListener {
        void onMessageLongClick(Message message);
    }

    public interface OnImageClickListener {
        void onImageClick(String imageUrl);
    }

    public void setOnImageClickListener(OnImageClickListener listener) {
        this.imageClickListener = listener;
    }

    public ChatMessageAdapter(String currentUserId, OnMessageLongClickListener longClickListener) {
        this.currentUserId = currentUserId;
        this.longClickListener = longClickListener;
    }

    private OnReactionClickListener reactionClickListener;

    public interface OnReactionClickListener {
        void onReactionClick(Message message);
    }

    public void setOnReactionClickListener(OnReactionClickListener listener) {
        this.reactionClickListener = listener;
    }

    public void setReceiverAvatarUrl(String url) {
        this.receiverAvatarUrl = url;
        notifyDataSetChanged();
    }

    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public List<Message> getLastMessages(int count) {
        int start = Math.max(0, messages.size() - count);
        return new ArrayList<>(messages.subList(start, messages.size()));
    }

    public void updateMessage(Message updatedMsg) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getId().equals(updatedMsg.getId())) {
                messages.set(i, updatedMsg);
                notifyItemChanged(i);
                return;
            }
        }
    }

    public void removeMessageById(String msgId) {
        for (int i = 0; i < messages.size(); i++) {
            if (messages.get(i).getId().equals(msgId)) {
                messages.remove(i);
                notifyItemRemoved(i);
                return;
            }
        }
    }

    public void removeMessage(Message message) {
        removeMessageById(message.getId());
    }

    @Override
    public int getItemViewType(int position) {
        Message msg = messages.get(position);
        return msg.getSenderId().equals(currentUserId) ? VIEW_TYPE_SENT : VIEW_TYPE_RECEIVED;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_SENT) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_sent, parent, false);
            return new SentViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_message_received, parent, false);
            return new ReceivedViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg = messages.get(position);
        if (holder instanceof SentViewHolder) {
            ((SentViewHolder) holder).bind(msg, longClickListener, reactionClickListener, imageClickListener);
        } else if (holder instanceof ReceivedViewHolder) {
            ((ReceivedViewHolder) holder).bind(msg, receiverAvatarUrl, longClickListener, reactionClickListener, imageClickListener);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    // ---------- ViewHolders ----------
    static class SentViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvContent;
        private final TextView tvTime;
        private final ImageView ivImage; // optional for image messages
        private final TextView tvReaction;

        SentViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tvMessageContent);
            tvTime = itemView.findViewById(R.id.tvMessageTime);
            ivImage = itemView.findViewById(R.id.ivMessageImage); // may be null in layout
            tvReaction = itemView.findViewById(R.id.tvReaction);
        }

        void bind(Message msg, OnMessageLongClickListener listener, OnReactionClickListener reactionClickListener, OnImageClickListener imageClickListener) {
            if ("image".equals(msg.getType())) {
                if (ivImage != null) {
                    ivImage.setVisibility(View.VISIBLE);
                    Glide.with(itemView.getContext())
                            .load(msg.getContent())
                            .into(ivImage);
                    ivImage.setOnClickListener(v -> {
                        if (imageClickListener != null) imageClickListener.onImageClick(msg.getContent());
                    });
                    tvContent.setVisibility(View.GONE);
                }
            } else {
                if (ivImage != null) ivImage.setVisibility(View.GONE);
                tvContent.setVisibility(View.VISIBLE);
                tvContent.setText(msg.getContent());
            }
            tvTime.setText(formatTime(msg.getTimestamp()));

            if (tvReaction != null) {
                if (msg.getReactions() != null && !msg.getReactions().isEmpty()) {
                    tvReaction.setVisibility(View.VISIBLE);
                    java.util.Set<String> uniqueEmojis = new java.util.LinkedHashSet<>();
                    for (String emoji : msg.getReactions().values()) {
                        uniqueEmojis.add(emoji);
                        if (uniqueEmojis.size() == 3) break;
                    }
                    String display = android.text.TextUtils.join("", uniqueEmojis);
                    if (msg.getReactions().size() > 1) {
                        display += " " + msg.getReactions().size();
                    }
                    tvReaction.setText(display);
                    tvReaction.setOnClickListener(v -> {
                        if (reactionClickListener != null) reactionClickListener.onReactionClick(msg);
                    });
                } else {
                    tvReaction.setVisibility(View.GONE);
                }
            }

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onMessageLongClick(msg);
                    return true;
                }
                return false;
            });
        }
    }

    static class ReceivedViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvContent;
        private final TextView tvTime;
        private final ImageView ivImage;
        private final ImageView ivAvatar;
        private final TextView tvReaction;

        ReceivedViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tvMessageContent);
            tvTime = itemView.findViewById(R.id.tvMessageTime);
            ivImage = itemView.findViewById(R.id.ivMessageImage);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvReaction = itemView.findViewById(R.id.tvReaction);
        }

        void bind(Message msg, String receiverAvatarUrl, OnMessageLongClickListener listener, OnReactionClickListener reactionClickListener, OnImageClickListener imageClickListener) {
            if ("image".equals(msg.getType())) {
                if (ivImage != null) {
                    ivImage.setVisibility(View.VISIBLE);
                    Glide.with(itemView.getContext())
                            .load(msg.getContent())
                            .into(ivImage);
                    ivImage.setOnClickListener(v -> {
                        if (imageClickListener != null) imageClickListener.onImageClick(msg.getContent());
                    });
                    tvContent.setVisibility(View.GONE);
                }
            } else {
                if (ivImage != null) ivImage.setVisibility(View.GONE);
                tvContent.setVisibility(View.VISIBLE);
                tvContent.setText(msg.getContent());
            }
            tvTime.setText(formatTime(msg.getTimestamp()));
            // Load receiver's avatar
            if (ivAvatar != null) {
                if (receiverAvatarUrl != null && !receiverAvatarUrl.isEmpty()) {
                    Glide.with(itemView.getContext())
                            .load(receiverAvatarUrl)
                            .circleCrop()
                            .placeholder(R.drawable.ic_launcher)
                            .into(ivAvatar);
                } else {
                    ivAvatar.setImageResource(R.drawable.ic_launcher);
                }
            }

            if (tvReaction != null) {
                if (msg.getReactions() != null && !msg.getReactions().isEmpty()) {
                    tvReaction.setVisibility(View.VISIBLE);
                    java.util.Set<String> uniqueEmojis = new java.util.LinkedHashSet<>();
                    for (String emoji : msg.getReactions().values()) {
                        uniqueEmojis.add(emoji);
                        if (uniqueEmojis.size() == 3) break;
                    }
                    String display = android.text.TextUtils.join("", uniqueEmojis);
                    if (msg.getReactions().size() > 1) {
                        display += " " + msg.getReactions().size();
                    }
                    tvReaction.setText(display);
                    tvReaction.setOnClickListener(v -> {
                        if (reactionClickListener != null) reactionClickListener.onReactionClick(msg);
                    });
                } else {
                    tvReaction.setVisibility(View.GONE);
                }
            }

            itemView.setOnLongClickListener(v -> {
                if (listener != null) {
                    listener.onMessageLongClick(msg);
                    return true;
                }
                return false;
            });
        }
    }

    private static String formatTime(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }
    // Return all messages (used for translate)
    public List<Message> getAllMessages() {
        return new ArrayList<>(messages);
    }

}

