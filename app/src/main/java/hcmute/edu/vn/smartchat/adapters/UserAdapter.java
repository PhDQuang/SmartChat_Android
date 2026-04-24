package hcmute.edu.vn.smartchat.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import de.hdodenhof.circleimageview.CircleImageView;
import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.models.User;

public class UserAdapter extends RecyclerView.Adapter<UserAdapter.UserViewHolder> {
    public interface OnUserClickListener {
        void onUserClick(User user);
    }

    private final List<User> users;
    private final boolean selectable;
    private final OnUserClickListener listener;
    private final Set<String> selectedUserIds = new HashSet<>();

    public UserAdapter(List<User> users, boolean selectable, OnUserClickListener listener) {
        this.users = users;
        this.selectable = selectable;
        this.listener = listener;
    }

    @NonNull
    @Override
    public UserViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_user, parent, false);
        return new UserViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull UserViewHolder holder, int position) {
        User user = users.get(position);
        holder.tvName.setText(user.getName());
        holder.tvStatus.setText(user.getStatus());
        holder.ivAvatar.setImageResource(R.drawable.ic_user_avatar);
        holder.cbSelect.setVisibility(selectable ? View.VISIBLE : View.GONE);
        holder.cbSelect.setChecked(selectedUserIds.contains(user.getUid()));
        holder.itemView.setOnClickListener(v -> {
            if (selectable) {
                toggleSelection(user.getUid());
                notifyItemChanged(position);
            } else if (listener != null) {
                listener.onUserClick(user);
            }
        });
        holder.cbSelect.setOnClickListener(v -> {
            toggleSelection(user.getUid());
            notifyItemChanged(position);
        });
    }

    private void toggleSelection(String uid) {
        if (selectedUserIds.contains(uid)) {
            selectedUserIds.remove(uid);
        } else {
            selectedUserIds.add(uid);
        }
    }

    public Set<String> getSelectedUserIds() {
        return selectedUserIds;
    }

    @Override
    public int getItemCount() {
        return users.size();
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        CircleImageView ivAvatar;
        TextView tvName;
        TextView tvStatus;
        CheckBox cbSelect;

        public UserViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatar = itemView.findViewById(R.id.ivAvatar);
            tvName = itemView.findViewById(R.id.tvName);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            cbSelect = itemView.findViewById(R.id.cbSelect);
        }
    }
}
