package com.example.smartchat.ui;

import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.smartchat.databinding.ItemCommentBinding;
import com.example.smartchat.models.Comment;
import java.util.ArrayList;
import java.util.List;

public class CommentsAdapter extends RecyclerView.Adapter<CommentsAdapter.CommentViewHolder> {

    private final List<Comment> comments = new ArrayList<>();

    public void setComments(List<Comment> newComments) {
        comments.clear();
        comments.addAll(newComments);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCommentBinding binding = ItemCommentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new CommentViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        holder.bind(comments.get(position));
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    static class CommentViewHolder extends RecyclerView.ViewHolder {
        private final ItemCommentBinding binding;

        CommentViewHolder(ItemCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Comment comment) {
            binding.tvUserName.setText(comment.getUserName());
            binding.tvCommentText.setText(comment.getText());
            
            if (comment.getUserAvatar() != null && !comment.getUserAvatar().isEmpty()) {
                com.bumptech.glide.Glide.with(binding.getRoot().getContext())
                    .load(comment.getUserAvatar())
                    .placeholder(com.example.smartchat.R.drawable.ic_launcher)
                    .into(binding.ivUserAvatar);
            } else {
                binding.ivUserAvatar.setImageResource(com.example.smartchat.R.drawable.ic_launcher);
            }
        }
    }
}
