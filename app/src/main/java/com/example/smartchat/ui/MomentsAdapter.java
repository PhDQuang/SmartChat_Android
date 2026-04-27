package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.smartchat.R;
import com.example.smartchat.databinding.ItemMomentBinding;
import com.example.smartchat.models.Comment;
import com.example.smartchat.models.Moment;
import com.example.smartchat.models.User;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import android.text.format.DateUtils;
import android.app.AlertDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class MomentsAdapter extends RecyclerView.Adapter<MomentsAdapter.MomentViewHolder> {

    private final List<Moment> moments = new ArrayList<>();
    private final String currentUserId;

    public MomentsAdapter() {
        this.currentUserId = FirebaseAuth.getInstance().getCurrentUser().getUid();
    }

    public void setMoments(List<Moment> newMoments) {
        moments.clear();
        moments.addAll(newMoments);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MomentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemMomentBinding binding = ItemMomentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new MomentViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull MomentViewHolder holder, int position) {
        holder.bind(moments.get(position));
    }

    @Override
    public int getItemCount() {
        return moments.size();
    }

    class MomentViewHolder extends RecyclerView.ViewHolder {
        private final ItemMomentBinding binding;
        private final CommentsAdapter commentsAdapter;
        private boolean commentsVisible = false;

        MomentViewHolder(ItemMomentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.commentsAdapter = new CommentsAdapter();
            binding.recyclerViewComments.setLayoutManager(new LinearLayoutManager(binding.getRoot().getContext()));
            binding.recyclerViewComments.setAdapter(commentsAdapter);
        }

        void bind(Moment moment) {
            binding.tvUserName.setText(moment.getUserName());
            binding.tvCaption.setText(moment.getCaption());
            
            String timeAgo = DateUtils.getRelativeTimeSpanString(moment.getTimestamp(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();
            binding.tvTime.setText(timeAgo);

            Glide.with(binding.getRoot().getContext())
                .load(moment.getImageUrl())
                .into(binding.ivMomentImage);

            if (moment.getUserAvatar() != null && !moment.getUserAvatar().isEmpty()) {
                Glide.with(binding.getRoot().getContext()).load(moment.getUserAvatar()).into(binding.ivUserAvatar);
            } else {
                binding.ivUserAvatar.setImageResource(R.drawable.ic_launcher);
            }

            // Likes Logic
            Map<String, Boolean> likes = moment.getLikes();
            if (likes == null) likes = new HashMap<>();
            int likeCount = likes.size();
            binding.tvLikeCount.setText(likeCount + " lượt thích");
            
            binding.tvLikeCount.setOnClickListener(v -> showLikesDialog(moment.getLikes()));

            boolean isLiked = likes.containsKey(currentUserId);
            com.google.android.material.button.MaterialButton btnLike = (com.google.android.material.button.MaterialButton) binding.btnLike;
            if (isLiked) {
                btnLike.setIconResource(android.R.drawable.btn_star_big_on);
                btnLike.setTextColor(binding.getRoot().getContext().getColor(R.color.primary));
            } else {
                btnLike.setIconResource(android.R.drawable.btn_star_big_off);
                btnLike.setTextColor(0xFFFFFFFF);
            }

            binding.btnLike.setOnClickListener(v -> {
                DatabaseReference likeRef = FirebaseDatabase.getInstance().getReference("moments").child(moment.getId()).child("likes").child(currentUserId);
                if (isLiked) {
                    likeRef.removeValue();
                } else {
                    likeRef.setValue(true);
                }
            });

            // Comments Toggle
            binding.tvCommentCount.setText(moment.getCommentCount() + " bình luận");
            binding.btnComment.setOnClickListener(v -> {
                commentsVisible = !commentsVisible;
                binding.layoutComments.setVisibility(commentsVisible ? View.VISIBLE : View.GONE);
                if (commentsVisible) {
                    fetchComments(moment.getId());
                }
            });

            // Send Comment
            binding.btnSendComment.setOnClickListener(v -> {
                String commentText = binding.etComment.getText().toString().trim();
                if (!commentText.isEmpty()) {
                    postComment(moment.getId(), commentText);
                    binding.etComment.setText("");
                }
            });
        }

        private void showLikesDialog(Map<String, Boolean> likes) {
            if (likes == null || likes.isEmpty()) return;
            
            View dialogView = LayoutInflater.from(binding.getRoot().getContext()).inflate(R.layout.dialog_likes_list, null);
            RecyclerView rv = dialogView.findViewById(R.id.recyclerViewLikes);
            rv.setLayoutManager(new LinearLayoutManager(binding.getRoot().getContext()));
            
            List<User> userList = new ArrayList<>();
            LikesListAdapter adapter = new LikesListAdapter(userList);
            rv.setAdapter(adapter);
            
            for (String uid : likes.keySet()) {
                FirebaseDatabase.getInstance().getReference("users").child(uid).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        User user = snapshot.getValue(User.class);
                        if (user != null) {
                            userList.add(user);
                            adapter.notifyDataSetChanged();
                        }
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });
            }

            new AlertDialog.Builder(binding.getRoot().getContext())
                .setTitle("Người đã thích")
                .setView(dialogView)
                .setPositiveButton("Đóng", null)
                .show();
        }

        private void fetchComments(String momentId) {
            DatabaseReference commentsRef = FirebaseDatabase.getInstance().getReference("moment_comments").child(momentId);
            commentsRef.addValueEventListener(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    List<Comment> comments = new ArrayList<>();
                    for (DataSnapshot data : snapshot.getChildren()) {
                        Comment comment = data.getValue(Comment.class);
                        if (comment != null) comments.add(comment);
                    }
                    commentsAdapter.setComments(comments);
                    binding.tvCommentCount.setText(comments.size() + " bình luận");
                    FirebaseDatabase.getInstance().getReference("moments").child(momentId).child("commentCount").setValue(comments.size());
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }

        private void postComment(String momentId, String text) {
            DatabaseReference commentsRef = FirebaseDatabase.getInstance().getReference("moment_comments").child(momentId).push();
            String commentId = commentsRef.getKey();
            
            DatabaseReference userRef = FirebaseDatabase.getInstance().getReference("users").child(currentUserId);
            userRef.addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String name = snapshot.child("name").getValue(String.class);
                    String avatar = snapshot.child("avatarUrl").getValue(String.class);
                    Comment comment = new Comment(commentId, currentUserId, name, avatar, text, System.currentTimeMillis());
                    commentsRef.setValue(comment);
                }
                @Override public void onCancelled(@NonNull DatabaseError error) {}
            });
        }
    }

    // Inner class for Likes List
    static class LikesListAdapter extends RecyclerView.Adapter<LikesListAdapter.ViewHolder> {
        private final List<User> users;
        LikesListAdapter(List<User> users) { this.users = users; }

        @NonNull
        @Override public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_like_user, parent, false);
            return new ViewHolder(v);
        }

        @Override public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            User user = users.get(position);
            holder.tvName.setText(user.getName());
            Glide.with(holder.itemView.getContext()).load(user.getAvatarUrl()).placeholder(R.drawable.ic_launcher).into(holder.ivAvatar);
        }

        @Override public int getItemCount() { return users.size(); }

        static class ViewHolder extends RecyclerView.ViewHolder {
            android.widget.ImageView ivAvatar;
            android.widget.TextView tvName;
            ViewHolder(View v) {
                super(v);
                ivAvatar = v.findViewById(R.id.ivUserAvatar);
                tvName = v.findViewById(R.id.tvUserName);
            }
        }
    }
}
