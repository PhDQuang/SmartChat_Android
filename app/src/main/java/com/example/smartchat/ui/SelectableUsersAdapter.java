package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartchat.databinding.ItemUserSelectableBinding;
import com.example.smartchat.models.User;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SelectableUsersAdapter extends RecyclerView.Adapter<SelectableUsersAdapter.ViewHolder> {

    private List<User> users = new ArrayList<>();
    private Set<String> selectedUserIds = new HashSet<>();

    public void setUsers(List<User> users) {
        this.users = users;
        notifyDataSetChanged();
    }

    public Set<String> getSelectedUserIds() {
        return selectedUserIds;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemUserSelectableBinding binding = ItemUserSelectableBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(users.get(position));
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private ItemUserSelectableBinding binding;

        ViewHolder(ItemUserSelectableBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(User user) {
            binding.tvName.setText(user.getName() + " (" + user.getEmail() + ")");
            binding.checkbox.setChecked(selectedUserIds.contains(user.getId()));

            binding.getRoot().setOnClickListener(v -> {
                if (selectedUserIds.contains(user.getId())) {
                    selectedUserIds.remove(user.getId());
                    binding.checkbox.setChecked(false);
                } else {
                    selectedUserIds.add(user.getId());
                    binding.checkbox.setChecked(true);
                }
            });
        }
    }
}
