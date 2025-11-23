package com.example.ecommerceapp.models;

public class ReviewReaction {
    private int id;
    private int reviewId;
    private int userId;
    private boolean isHelpful;
    private String reactionDate;

    public ReviewReaction() {}

    public ReviewReaction(int reviewId, int userId, boolean isHelpful, String reactionDate) {
        this.reviewId = reviewId;
        this.userId = userId;
        this.isHelpful = isHelpful;
        this.reactionDate = reactionDate;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getReviewId() { return reviewId; }
    public void setReviewId(int reviewId) { this.reviewId = reviewId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public boolean isHelpful() { return isHelpful; }
    public void setHelpful(boolean helpful) { isHelpful = helpful; }

    public String getReactionDate() { return reactionDate; }
    public void setReactionDate(String reactionDate) { this.reactionDate = reactionDate; }
}
