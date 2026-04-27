package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartchat.databinding.ItemFriendRequestBinding;
import com.example.smartchat.models.FriendRequest;

import java.util.ArrayList;
import java.util.List;

public class FriendRequestAdapter extends RecyclerView.Adapter<FriendRequestAdapter.ViewHolder> {

    private List<FriendRequest> requests = new ArrayList<>();
    private OnRequestListener listener;

    public interface OnRequestListener {
        void onAccept(FriendRequest request);
        void onDecline(FriendRequest request);
    }

    public FriendRequestAdapter(OnRequestListener listener) {
        this.listener = listener;
    }

    public void setRequests(List<FriendRequest> requests) {
        this.requests = requests;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFriendRequestBinding binding = ItemFriendRequestBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(requests.get(position));
    }

    @Override
    public int getItemCount() {
        return requests.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private ItemFriendRequestBinding binding;

        ViewHolder(ItemFriendRequestBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(FriendRequest request) {
            binding.tvSenderName.setText(request.getSenderName() + " muốn kết bạn");
            binding.btnAccept.setOnClickListener(v -> listener.onAccept(request));
            binding.btnDecline.setOnClickListener(v -> listener.onDecline(request));

            com.google.firebase.database.FirebaseDatabase.getInstance()
                .getReference("users").child(request.getSenderId()).child("avatarUrl")
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@androidx.annotation.NonNull com.google.firebase.database.DataSnapshot snapshot) {
                        String url = snapshot.getValue(String.class);
                        if (url != null && !url.isEmpty()) {
                            com.bumptech.glide.Glide.with(itemView.getContext())
                                    .load(url)
                                    .placeholder(com.example.smartchat.R.drawable.ic_launcher)
                                    .into(binding.ivSenderAvatar);
                        } else {
                            binding.ivSenderAvatar.setImageResource(com.example.smartchat.R.drawable.ic_launcher);
                        }
                    }
                    @Override
                    public void onCancelled(@androidx.annotation.NonNull com.google.firebase.database.DatabaseError error) {}
                });
        }
    }
}
