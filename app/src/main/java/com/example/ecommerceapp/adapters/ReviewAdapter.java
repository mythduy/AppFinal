package com.example.ecommerceapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RatingBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.ecommerceapp.R;
import com.example.ecommerceapp.database.DatabaseHelper;
import com.example.ecommerceapp.models.Review;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.imageview.ShapeableImageView;
import java.util.ArrayList;
import java.util.List;

public class ReviewAdapter extends RecyclerView.Adapter<ReviewAdapter.ReviewViewHolder> {
    private Context context;
    private List<Review> reviews;
    private DatabaseHelper databaseHelper;
    private int currentUserId;
    private boolean isAdmin;
    private OnReplyClickListener replyClickListener;

    public interface OnReplyClickListener {
        void onReplyClick(Review review);
    }

    public ReviewAdapter(Context context, int currentUserId, boolean isAdmin) {
        this.context = context;
        this.reviews = new ArrayList<>();
        this.databaseHelper = new DatabaseHelper(context);
        this.currentUserId = currentUserId;
        this.isAdmin = isAdmin;
    }

    public void setOnReplyClickListener(OnReplyClickListener listener) {
        this.replyClickListener = listener;
    }

    @NonNull
    @Override
    public ReviewViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_review, parent, false);
        return new ReviewViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReviewViewHolder holder, int position) {
        Review review = reviews.get(position);
        
        holder.tvUserName.setText(review.getUserName());
        holder.tvReviewDate.setText(review.getFormattedDate());
        holder.tvComment.setText(review.getComment());
        holder.ratingBar.setRating(review.getRating());
        holder.tvRating.setText(String.format("%.1f", review.getRating()));
        
        // Show verified purchase badge
        if (review.isVerifiedPurchase()) {
            holder.cvVerifiedBadge.setVisibility(View.VISIBLE);
        } else {
            holder.cvVerifiedBadge.setVisibility(View.GONE);
        }
        
        // Show seller reply if exists
        if (review.hasSellerReply()) {
            holder.cvSellerReply.setVisibility(View.VISIBLE);
            holder.tvSellerReply.setText(review.getSellerReply());
            holder.tvReplyDate.setText(review.getFormattedReplyDate());
        } else {
            holder.cvSellerReply.setVisibility(View.GONE);
        }
        
        // Set helpful and unhelpful counts
        holder.tvHelpfulCount.setText(String.valueOf(review.getHelpfulCount()));
        holder.tvUnhelpfulCount.setText(String.valueOf(review.getUnhelpfulCount()));
        
        // Get user's current reaction
        int userReaction = databaseHelper.getUserReactionForReview(review.getId(), currentUserId);
        
        // Update button states
        if (userReaction == 1) {
            // User voted helpful
            holder.btnHelpful.setStrokeColorResource(R.color.colorAccent);
            holder.btnHelpful.setTextColor(context.getResources().getColor(R.color.colorAccent));
            holder.btnUnhelpful.setStrokeColorResource(android.R.color.darker_gray);
            holder.btnUnhelpful.setTextColor(context.getResources().getColor(R.color.textSecondary));
        } else if (userReaction == -1) {
            // User voted unhelpful
            holder.btnHelpful.setStrokeColorResource(android.R.color.darker_gray);
            holder.btnHelpful.setTextColor(context.getResources().getColor(R.color.textSecondary));
            holder.btnUnhelpful.setStrokeColorResource(R.color.colorAccent);
            holder.btnUnhelpful.setTextColor(context.getResources().getColor(R.color.colorAccent));
        } else {
            // No reaction
            holder.btnHelpful.setStrokeColorResource(android.R.color.darker_gray);
            holder.btnHelpful.setTextColor(context.getResources().getColor(R.color.textSecondary));
            holder.btnUnhelpful.setStrokeColorResource(android.R.color.darker_gray);
            holder.btnUnhelpful.setTextColor(context.getResources().getColor(R.color.textSecondary));
        }
        
        // Handle helpful button click
        holder.btnHelpful.setOnClickListener(v -> {
            // Add scale animation
            v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                .start();
            
            databaseHelper.toggleReviewReaction(review.getId(), currentUserId, true);
            
            // Refresh counts from database
            Review updated = databaseHelper.getReviewById(review.getId());
            if (updated != null) {
                review.setHelpfulCount(updated.getHelpfulCount());
                review.setUnhelpfulCount(updated.getUnhelpfulCount());
                
                // Update display
                notifyItemChanged(position);
            }
        });
        
        // Handle unhelpful button click
        holder.btnUnhelpful.setOnClickListener(v -> {
            // Add scale animation
            v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(100)
                .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                .start();
            
            databaseHelper.toggleReviewReaction(review.getId(), currentUserId, false);
            
            // Refresh counts from database
            Review updated = databaseHelper.getReviewById(review.getId());
            if (updated != null) {
                review.setHelpfulCount(updated.getHelpfulCount());
                review.setUnhelpfulCount(updated.getUnhelpfulCount());
                
                // Update display
                notifyItemChanged(position);
            }
        });
        
        // Show Reply button - ALWAYS VISIBLE FOR TESTING
        android.util.Log.d("ReviewAdapter", "isAdmin = " + isAdmin + ", currentUserId = " + currentUserId);
        
        // Hiển thị nút Reply cho TẤT CẢ để dễ test (sẽ check quyền khi click)
        holder.btnReply.setVisibility(View.VISIBLE);
        holder.btnReply.setOnClickListener(v -> {
            if (replyClickListener != null) {
                replyClickListener.onReplyClick(review);
            }
        });
        
        // Load user avatar with proper null checks
        String avatarUrl = review.getUserAvatar();
        if (avatarUrl != null && !avatarUrl.isEmpty() && !avatarUrl.equals("")) {
            java.io.File avatarFile = new java.io.File(avatarUrl);
            if (avatarFile.exists() && avatarFile.isFile()) {
                // Load from file path
                Glide.with(context)
                    .load(avatarFile)
                    .circleCrop()
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .error(R.drawable.ic_avatar_placeholder)
                    .into(holder.ivUserAvatar);
            } else if (avatarUrl.startsWith("http://") || avatarUrl.startsWith("https://")) {
                // Try loading as URL
                Glide.with(context)
                    .load(avatarUrl)
                    .circleCrop()
                    .placeholder(R.drawable.ic_avatar_placeholder)
                    .error(R.drawable.ic_avatar_placeholder)
                    .into(holder.ivUserAvatar);
            } else {
                // Invalid path, use placeholder
                holder.ivUserAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
            }
        } else {
            // No avatar URL, use placeholder
            holder.ivUserAvatar.setImageResource(R.drawable.ic_avatar_placeholder);
        }
    }

    @Override
    public int getItemCount() {
        return reviews.size();
    }

    public void updateReviews(List<Review> newReviews) {
        this.reviews.clear();
        if (newReviews != null) {
            this.reviews.addAll(newReviews);
        }
        notifyDataSetChanged();
    }

    static class ReviewViewHolder extends RecyclerView.ViewHolder {
        ShapeableImageView ivUserAvatar;
        TextView tvUserName, tvReviewDate, tvComment, tvRating;
        RatingBar ratingBar;
        MaterialCardView cvVerifiedBadge, cvSellerReply;
        TextView tvSellerReply, tvReplyDate, tvHelpfulCount, tvUnhelpfulCount;
        MaterialButton btnHelpful, btnUnhelpful, btnReply;

        public ReviewViewHolder(@NonNull View itemView) {
            super(itemView);
            ivUserAvatar = itemView.findViewById(R.id.ivUserAvatar);
            tvUserName = itemView.findViewById(R.id.tvUserName);
            tvReviewDate = itemView.findViewById(R.id.tvReviewDate);
            tvComment = itemView.findViewById(R.id.tvComment);
            tvRating = itemView.findViewById(R.id.tvRating);
            ratingBar = itemView.findViewById(R.id.ratingBar);
            cvVerifiedBadge = itemView.findViewById(R.id.cvVerifiedBadge);
            cvSellerReply = itemView.findViewById(R.id.cvSellerReply);
            tvSellerReply = itemView.findViewById(R.id.tvSellerReply);
            tvReplyDate = itemView.findViewById(R.id.tvReplyDate);
            tvHelpfulCount = itemView.findViewById(R.id.tvHelpfulCount);
            tvUnhelpfulCount = itemView.findViewById(R.id.tvUnhelpfulCount);
            btnHelpful = itemView.findViewById(R.id.btnHelpful);
            btnUnhelpful = itemView.findViewById(R.id.btnUnhelpful);
            btnReply = itemView.findViewById(R.id.btnReply);
        }
    }
}