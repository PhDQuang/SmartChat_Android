package hcmute.edu.vn.smartchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;

import java.util.List;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.models.Message;
import hcmute.edu.vn.smartchat.utils.TimeUtils;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public interface OnTranslateClickListener {
        void onTranslateClick(Message message);
    }

    private final List<Message> messages;
    private final OnTranslateClickListener listener;

    public MessageAdapter(List<Message> messages, OnTranslateClickListener listener) {
        this.messages = messages;
        this.listener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        String currentUid = FirebaseAuth.getInstance().getUid();
        return currentUid != null && currentUid.equals(messages.get(position).getSenderId()) ? 1 : 0;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == 1 ? R.layout.item_message_mine : R.layout.item_message_other;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        MessageViewHolder viewHolder = (MessageViewHolder) holder;
        Message message = messages.get(position);
        viewHolder.tvMessage.setText(message.getContent());
        viewHolder.tvTime.setText(TimeUtils.formatTime(message.getTimestamp()));
        viewHolder.tvTranslated.setVisibility(message.getTranslatedText() == null || message.getTranslatedText().isEmpty()
                ? View.GONE : View.VISIBLE);
        viewHolder.tvTranslated.setText(message.getTranslatedText());
        viewHolder.btnTranslate.setOnClickListener(v -> listener.onTranslateClick(message));

        if (Message.TYPE_IMAGE.equals(message.getType()) && message.getImageUrl() != null) {
            viewHolder.ivImage.setVisibility(View.VISIBLE);
            Glide.with(viewHolder.itemView.getContext())
                    .load(message.getImageUrl())
                    .placeholder(R.drawable.bg_avatar_placeholder)
                    .into(viewHolder.ivImage);
        } else {
            viewHolder.ivImage.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage;
        TextView tvTime;
        TextView tvTranslated;
        ImageView ivImage;
        ImageButton btnTranslate;

        public MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
            tvTranslated = itemView.findViewById(R.id.tvTranslated);
            ivImage = itemView.findViewById(R.id.ivImage);
            btnTranslate = itemView.findViewById(R.id.btnTranslate);
        }
    }
}
