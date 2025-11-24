package com.example.ecommerceapp.repository;

import com.example.ecommerceapp.models.Review;
import com.example.ecommerceapp.models.ReviewReaction;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ReviewRepository - Handles all Firebase operations for Reviews
 * Replaces DatabaseHelper review methods
 */
public class ReviewRepository extends BaseRepository {
    
    private static final String TAG = "ReviewRepository";
    private static final String COLLECTION_REVIEWS = "reviews";
    private static final String SUBCOLLECTION_REACTIONS = "reactions";
    
    // Singleton instance
    private static ReviewRepository instance;
    
    private ReviewRepository() {
        super();
    }
    
    public static synchronized ReviewRepository getInstance() {
        if (instance == null) {
            instance = new ReviewRepository();
        }
        return instance;
    }
    
    // ==================== REVIEW CRUD ====================
    
    /**
     * Add new review
     */
    public void addReview(int productId, String userId, double rating, String comment, 
                         OnReviewCallback callback) {
        Map<String, Object> reviewData = new HashMap<>();
        reviewData.put("productId", productId);
        reviewData.put("userId", userId);
        reviewData.put("rating", rating);
        reviewData.put("comment", comment);
        reviewData.put("reviewDate", System.currentTimeMillis());
        reviewData.put("helpfulCount", 0);
        reviewData.put("createdAt", System.currentTimeMillis());
        
        db.collection(COLLECTION_REVIEWS)
            .add(reviewData)
            .addOnSuccessListener(docRef -> {
                Review review = new Review();
                review.setId(docRef.getId().hashCode());
                review.setProductId(productId);
                review.setUserId(userId.hashCode());
                review.setRating((float) rating);
                review.setComment(comment);
                review.setHelpfulCount(0);
                
                callback.onSuccess(review);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get reviews for product
     */
    public void getProductReviews(int productId, OnReviewsCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("productId", productId)
            .orderBy("reviewDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Review> reviews = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    reviews.add(documentToReview(doc));
                }
                callback.onSuccess(reviews);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get reviews by user
     */
    public void getUserReviews(String userId, OnReviewsCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("userId", userId)
            .orderBy("reviewDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Review> reviews = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    reviews.add(documentToReview(doc));
                }
                callback.onSuccess(reviews);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Check if user has reviewed product
     */
    public void hasUserReviewedProduct(String userId, int productId, OnBooleanCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("userId", userId)
            .whereEqualTo("productId", productId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                callback.onResult(!querySnapshot.isEmpty());
            })
            .addOnFailureListener(e -> callback.onResult(false));
    }
    
    /**
     * Update review
     */
    public Task<Void> updateReview(String reviewId, double rating, String comment) {
        Map<String, Object> update = new HashMap<>();
        update.put("rating", rating);
        update.put("comment", comment);
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_REVIEWS)
                .document(reviewId)
                .update(update);
    }
    
    /**
     * Delete review
     */
    public Task<Void> deleteReview(String reviewId) {
        return db.collection(COLLECTION_REVIEWS)
                .document(reviewId)
                .delete();
    }
    
    /**
     * Add seller reply
     */
    public Task<Void> addSellerReply(String reviewId, String reply) {
        Map<String, Object> update = new HashMap<>();
        update.put("sellerReply", reply);
        update.put("replyDate", System.currentTimeMillis());
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_REVIEWS)
                .document(reviewId)
                .update(update);
    }
    
    /**
     * Calculate average rating for product
     */
    public void calculateProductRating(int productId, OnRatingCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("productId", productId)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (querySnapshot.isEmpty()) {
                    callback.onSuccess(0.0);
                    return;
                }
                
                double totalRating = 0.0;
                int count = 0;
                
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Double rating = doc.getDouble("rating");
                    if (rating != null) {
                        totalRating += rating;
                        count++;
                    }
                }
                
                double avgRating = count > 0 ? totalRating / count : 0.0;
                callback.onSuccess(avgRating);
            })
            .addOnFailureListener(e -> callback.onSuccess(0.0));
    }
    
    // ==================== REVIEW REACTIONS ====================
    
    /**
     * Add or update reaction to review
     */
    public void addReaction(String reviewId, String userId, boolean isHelpful, 
                           OnReactionCallback callback) {
        // Check if user already reacted
        db.collection(COLLECTION_REVIEWS)
            .document(reviewId)
            .collection(SUBCOLLECTION_REACTIONS)
            .whereEqualTo("userId", userId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                Map<String, Object> reactionData = new HashMap<>();
                reactionData.put("userId", userId);
                reactionData.put("isHelpful", isHelpful);
                reactionData.put("reactionDate", System.currentTimeMillis());
                
                if (!querySnapshot.isEmpty()) {
                    // Update existing reaction
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    doc.getReference().set(reactionData)
                        .addOnSuccessListener(aVoid -> {
                            updateHelpfulCount(reviewId);
                            callback.onSuccess();
                        })
                        .addOnFailureListener(callback::onFailure);
                } else {
                    // Add new reaction
                    db.collection(COLLECTION_REVIEWS)
                        .document(reviewId)
                        .collection(SUBCOLLECTION_REACTIONS)
                        .add(reactionData)
                        .addOnSuccessListener(docRef -> {
                            updateHelpfulCount(reviewId);
                            callback.onSuccess();
                        })
                        .addOnFailureListener(callback::onFailure);
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Remove reaction
     */
    public void removeReaction(String reviewId, String userId, OnReactionCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .document(reviewId)
            .collection(SUBCOLLECTION_REACTIONS)
            .whereEqualTo("userId", userId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    doc.getReference().delete()
                        .addOnSuccessListener(aVoid -> {
                            updateHelpfulCount(reviewId);
                            callback.onSuccess();
                        })
                        .addOnFailureListener(callback::onFailure);
                } else {
                    callback.onSuccess();
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get user's reaction to review
     */
    public void getUserReaction(String reviewId, String userId, OnUserReactionCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .document(reviewId)
            .collection(SUBCOLLECTION_REACTIONS)
            .whereEqualTo("userId", userId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    ReviewReaction reaction = new ReviewReaction();
                    reaction.setReviewId(reviewId.hashCode());
                    reaction.setUserId(userId.hashCode());
                    
                    Boolean isHelpful = doc.getBoolean("isHelpful");
                    reaction.setHelpful(isHelpful != null && isHelpful);
                    
                    callback.onSuccess(reaction);
                } else {
                    callback.onSuccess(null);
                }
            })
            .addOnFailureListener(e -> callback.onSuccess(null));
    }
    
    /**
     * Update helpful count for review
     */
    private void updateHelpfulCount(String reviewId) {
        db.collection(COLLECTION_REVIEWS)
            .document(reviewId)
            .collection(SUBCOLLECTION_REACTIONS)
            .whereEqualTo("isHelpful", true)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                int count = querySnapshot.size();
                Map<String, Object> update = new HashMap<>();
                update.put("helpfulCount", count);
                
                db.collection(COLLECTION_REVIEWS)
                    .document(reviewId)
                    .update(update);
            });
    }
    
    // ==================== HELPER METHODS ====================
    
    /**
     * Convert Firestore DocumentSnapshot to Review
     */
    private Review documentToReview(DocumentSnapshot doc) {
        Review review = new Review();
        review.setId(doc.getId().hashCode());
        
        Long productId = doc.getLong("productId");
        review.setProductId(productId != null ? productId.intValue() : 0);
        
        String userId = doc.getString("userId");
        review.setUserId(userId != null ? userId.hashCode() : 0);
        
        Double rating = doc.getDouble("rating");
        review.setRating(rating != null ? rating.floatValue() : 0.0f);
        
        review.setComment(doc.getString("comment"));
        
        Long reviewDate = doc.getLong("reviewDate");
        review.setReviewDate(reviewDate != null ? String.valueOf(reviewDate) : "");
        
        review.setSellerReply(doc.getString("sellerReply"));
        
        Long replyDate = doc.getLong("replyDate");
        review.setReplyDate(replyDate != null ? String.valueOf(replyDate) : null);
        
        Long helpfulCount = doc.getLong("helpfulCount");
        review.setHelpfulCount(helpfulCount != null ? helpfulCount.intValue() : 0);
        
        return review;
    }
    
    // ==================== CALLBACKS ====================
    
    public interface OnReviewCallback {
        void onSuccess(Review review);
        void onFailure(Exception e);
    }
    
    public interface OnReviewsCallback {
        void onSuccess(List<Review> reviews);
        void onFailure(Exception e);
    }
    
    /**
     * Get total review count for a product
     */
    public void getReviewCount(String productId, OnCountCallback callback) {
        db.collection(COLLECTION_REVIEWS)
            .whereEqualTo("productId", Integer.parseInt(productId))
            .get()
            .addOnSuccessListener(querySnapshot -> callback.onResult(querySnapshot.size()))
            .addOnFailureListener(e -> callback.onResult(0));
    }
    
    public interface OnBooleanCallback {
        void onResult(boolean result);
    }
    
    public interface OnCountCallback {
        void onResult(int count);
    }
    
    public interface OnRatingCallback {
        void onSuccess(double rating);
    }
    
    public interface OnReactionCallback {
        void onSuccess();
        void onFailure(Exception e);
    }
    
    public interface OnUserReactionCallback {
        void onSuccess(ReviewReaction reaction);
    }
}
