package com.example.ecommerceapp.repository;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * WishlistRepository - Handles all Firebase operations for Wishlist
 * Replaces DatabaseHelper wishlist methods
 */
public class WishlistRepository extends BaseRepository {
    
    private static final String TAG = "WishlistRepository";
    private static final String COLLECTION_WISHLIST = "wishlist";
    private static final String SUBCOLLECTION_ITEMS = "items";
    
    // Singleton instance
    private static WishlistRepository instance;
    
    private WishlistRepository() {
        super();
    }
    
    public static synchronized WishlistRepository getInstance() {
        if (instance == null) {
            instance = new WishlistRepository();
        }
        return instance;
    }
    
    // ==================== WISHLIST OPERATIONS ====================
    
    /**
     * Add product to wishlist
     */
    public void addToWishlist(String userId, int productId, OnWishlistCallback callback) {
        // Check if already in wishlist
        db.collection(COLLECTION_WISHLIST)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .whereEqualTo("productId", productId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (querySnapshot.isEmpty()) {
                    // Not in wishlist, add it
                    Map<String, Object> wishlistItem = new HashMap<>();
                    wishlistItem.put("productId", productId);
                    wishlistItem.put("addedDate", System.currentTimeMillis());
                    
                    db.collection(COLLECTION_WISHLIST)
                        .document(userId)
                        .collection(SUBCOLLECTION_ITEMS)
                        .add(wishlistItem)
                        .addOnSuccessListener(docRef -> callback.onSuccess())
                        .addOnFailureListener(callback::onFailure);
                } else {
                    // Already in wishlist
                    callback.onSuccess();
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Remove product from wishlist
     */
    public void removeFromWishlist(String userId, int productId, OnWishlistCallback callback) {
        db.collection(COLLECTION_WISHLIST)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .whereEqualTo("productId", productId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    doc.getReference().delete()
                        .addOnSuccessListener(aVoid -> callback.onSuccess())
                        .addOnFailureListener(callback::onFailure);
                } else {
                    callback.onSuccess();
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get all wishlist items for user
     */
    public void getWishlistItems(String userId, OnProductIdsCallback callback) {
        db.collection(COLLECTION_WISHLIST)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .orderBy("addedDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Integer> productIds = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Long productId = doc.getLong("productId");
                    if (productId != null) {
                        productIds.add(productId.intValue());
                    }
                }
                callback.onSuccess(productIds);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get all wishlist products with full product details
     * This joins wishlist items with product data
     */
    public void getWishlistProducts(String userId, ProductRepository.OnProductsCallback callback) {
        // First get wishlist product IDs
        getWishlistItems(userId, new OnProductIdsCallback() {
            @Override
            public void onSuccess(List<Integer> productIds) {
                if (productIds.isEmpty()) {
                    callback.onSuccess(new ArrayList<>());
                    return;
                }
                
                // Fetch full product details for each ID
                List<com.example.ecommerceapp.models.Product> products = new ArrayList<>();
                final int[] fetchCount = {0}; // Track completed fetches
                final boolean[] hasError = {false}; // Track if any error occurred
                
                ProductRepository productRepo = ProductRepository.getInstance();
                
                for (Integer productId : productIds) {
                    productRepo.getProductById(String.valueOf(productId), new ProductRepository.OnProductCallback() {
                        @Override
                        public void onSuccess(com.example.ecommerceapp.models.Product product) {
                            synchronized (products) {
                                if (!hasError[0]) {
                                    products.add(product);
                                    fetchCount[0]++;
                                    
                                    // If all products fetched, return results
                                    if (fetchCount[0] == productIds.size()) {
                                        callback.onSuccess(products);
                                    }
                                }
                            }
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            synchronized (products) {
                                if (!hasError[0]) {
                                    hasError[0] = true;
                                    callback.onFailure(e);
                                }
                            }
                        }
                    });
                }
            }
            
            @Override
            public void onFailure(Exception e) {
                callback.onFailure(e);
            }
        });
    }
    
    /**
     * Check if product is in wishlist
     */
    public void isInWishlist(String userId, int productId, OnBooleanCallback callback) {
        db.collection(COLLECTION_WISHLIST)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .whereEqualTo("productId", productId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                callback.onResult(!querySnapshot.isEmpty());
            })
            .addOnFailureListener(e -> callback.onResult(false));
    }
    
    /**
     * Clear all wishlist items for user
     */
    public void clearWishlist(String userId, OnWishlistCallback callback) {
        db.collection(COLLECTION_WISHLIST)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                // Delete all items
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    doc.getReference().delete();
                }
                callback.onSuccess();
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get wishlist item count
     */
    public void getWishlistCount(String userId, OnCountCallback callback) {
        db.collection(COLLECTION_WISHLIST)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                callback.onSuccess(querySnapshot.size());
            })
            .addOnFailureListener(e -> callback.onSuccess(0));
    }
    
    // ==================== CALLBACKS ====================
    
    public interface OnWishlistCallback {
        void onSuccess();
        void onFailure(Exception e);
    }
    
    public interface OnProductIdsCallback {
        void onSuccess(List<Integer> productIds);
        void onFailure(Exception e);
    }
    
    public interface OnBooleanCallback {
        void onResult(boolean result);
    }
    
    public interface OnCountCallback {
        void onSuccess(int count);
    }
}
