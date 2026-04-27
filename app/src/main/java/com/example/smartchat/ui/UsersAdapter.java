package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartchat.R;
import com.example.smartchat.databinding.ItemUserBinding;
import com.example.smartchat.models.User;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple adapter to display a list of users. When a user item is clicked, the provided
 * listener receives the selected {@link User} object.
 */
public class UsersAdapter extends RecyclerView.Adapter<UsersAdapter.UserViewHolder> {

    /** Listener for item click */
    public interface OnUserClickListener {
        void onUserClicked(User user);
        void onUserLongClicked(User user);
    }

    private final List<User> users = new ArrayList<>();
    private final OnUserClickListener listener;
    private java.util.Map<String, String> nicknames = new java.util.HashMap<>();

    public UsersAdapter(OnUserClickListener listener) {
        this.listener = listener;
    }

    public void setUsers(List<User> newUsers) {
        users.clear();
        users.addAll(newUsers);
        notifyDataSetChanged();
    }

    public void setNicknames(java.util.Map<String, String> nicknameMap) {
        this.nicknames = nicknameMap;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemUserBinding binding = ItemUserBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new UserViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        holder.bind(users.get(position));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class UserViewHolder extends RecyclerView.ViewHolder {
        private final ItemUserBinding binding;
        UserViewHolder(ItemUserBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
        void bind(User user) {
            if (nicknames != null && nicknames.containsKey(user.getId())) {
                binding.tvName.setText(nicknames.get(user.getId()));
            } else {
                binding.tvName.setText(user.getName());
            }
            binding.tvEmail.setText(user.getEmail());
            if (user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                com.bumptech.glide.Glide.with(binding.getRoot().getContext())
                    .load(user.getAvatarUrl())
                    .into(binding.ivAvatar);
            } else {
                binding.ivAvatar.setImageResource(R.drawable.ic_launcher);
            }
            binding.getRoot().setOnClickListener(v -> listener.onUserClicked(user));
            binding.getRoot().setOnLongClickListener(v -> {
                listener.onUserLongClicked(user);
                return true;
            });
        }
    }
}
