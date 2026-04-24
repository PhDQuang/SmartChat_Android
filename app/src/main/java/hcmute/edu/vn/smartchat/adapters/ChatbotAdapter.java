package hcmute.edu.vn.smartchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.models.ChatbotMessage;

public class ChatbotAdapter extends RecyclerView.Adapter<ChatbotAdapter.ChatbotViewHolder> {
    private final List<ChatbotMessage> messages;

    public ChatbotAdapter(List<ChatbotMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public ChatbotViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == 1 ? R.layout.item_chatbot_user : R.layout.item_chatbot_assistant;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new ChatbotViewHolder(view);
    }

    @Override
    public int getItemViewType(int position) {
        return "user".equals(messages.get(position).getRole()) ? 1 : 0;
    }

    @Override
    public void onBindViewHolder(@NonNull ChatbotViewHolder holder, int position) {
        holder.tvMessage.setText(messages.get(position).getContent());
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatbotViewHolder extends RecyclerView.ViewHolder {
        TextView tvMessage;

        public ChatbotViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMessage = itemView.findViewById(R.id.tvMessage);
        }
    }
}
