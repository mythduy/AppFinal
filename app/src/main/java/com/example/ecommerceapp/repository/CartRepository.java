package com.example.ecommerceapp.repository;

import com.example.ecommerceapp.models.CartItem;
import com.example.ecommerceapp.models.Product;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CartRepository - Handles all Firebase operations for Shopping Cart
 * Replaces DatabaseHelper cart methods
 */
public class CartRepository extends BaseRepository {
    
    private static final String TAG = "CartRepository";
    private static final String COLLECTION_CARTS = "carts";
    private static final String SUBCOLLECTION_ITEMS = "items";
    
    // Singleton instance
    private static CartRepository instance;
    
    private CartRepository() {
        super();
    }
    
    public static synchronized CartRepository getInstance() {
        if (instance == null) {
            instance = new CartRepository();
        }
        return instance;
    }
    
    // ==================== CART OPERATIONS ====================
    
    /**
     * Add item to cart
     */
    public void addToCart(String userId, int productId, int quantity, OnCartCallback callback) {
        // Check if item already exists in cart
        db.collection(COLLECTION_CARTS)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .whereEqualTo("productId", productId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    // Item exists, update quantity
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    Long currentQty = doc.getLong("quantity");
                    int newQty = (currentQty != null ? currentQty.intValue() : 0) + quantity;
                    
                    Map<String, Object> update = new HashMap<>();
                    update.put("quantity", newQty);
                    update.put("updatedAt", System.currentTimeMillis());
                    
                    doc.getReference().update(update)
                        .addOnSuccessListener(aVoid -> callback.onSuccess())
                        .addOnFailureListener(callback::onFailure);
                } else {
                    // Item doesn't exist, create new
                    Map<String, Object> cartItem = new HashMap<>();
                    cartItem.put("productId", productId);
                    cartItem.put("quantity", quantity);
                    cartItem.put("addedAt", System.currentTimeMillis());
                    cartItem.put("updatedAt", System.currentTimeMillis());
                    
                    db.collection(COLLECTION_CARTS)
                        .document(userId)
                        .collection(SUBCOLLECTION_ITEMS)
                        .add(cartItem)
                        .addOnSuccessListener(docRef -> callback.onSuccess())
                        .addOnFailureListener(callback::onFailure);
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get all cart items for user
     */
    public void getCartItems(String userId, OnCartItemsCallback callback) {
        db.collection(COLLECTION_CARTS)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .orderBy("addedAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<CartItem> items = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    CartItem item = new CartItem();
                    item.setId(doc.getId().hashCode());
                    
                    Long productId = doc.getLong("productId");
                    item.setProductId(productId != null ? productId.intValue() : 0);
                    
                    Long quantity = doc.getLong("quantity");
                    item.setQuantity(quantity != null ? quantity.intValue() : 0);
                    
                    items.add(item);
                }
                callback.onSuccess(items);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Update cart item quantity
     */
    public void updateCartItemQuantity(String userId, int productId, int newQuantity, 
                                       OnCartCallback callback) {
        db.collection(COLLECTION_CARTS)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .whereEqualTo("productId", productId)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    
                    Map<String, Object> update = new HashMap<>();
                    update.put("quantity", newQuantity);
                    update.put("updatedAt", System.currentTimeMillis());
                    
                    doc.getReference().update(update)
                        .addOnSuccessListener(aVoid -> callback.onSuccess())
                        .addOnFailureListener(callback::onFailure);
                } else {
                    callback.onFailure(new Exception("Cart item not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Remove item from cart
     */
    public void removeFromCart(String userId, int productId, OnCartCallback callback) {
        db.collection(COLLECTION_CARTS)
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
                    callback.onFailure(new Exception("Cart item not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Clear all cart items for user
     */
    public void clearCart(String userId, OnCartCallback callback) {
        db.collection(COLLECTION_CARTS)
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
     * Get cart item count
     */
    public void getCartItemCount(String userId, OnCountCallback callback) {
        db.collection(COLLECTION_CARTS)
            .document(userId)
            .collection(SUBCOLLECTION_ITEMS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                int totalCount = 0;
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Long quantity = doc.getLong("quantity");
                    totalCount += (quantity != null ? quantity.intValue() : 0);
                }
                callback.onSuccess(totalCount);
            })
            .addOnFailureListener(e -> callback.onSuccess(0));
    }
    
    /**
     * Check if product is in cart
     */
    public void isProductInCart(String userId, int productId, OnBooleanCallback callback) {
        db.collection(COLLECTION_CARTS)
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
    
    // ==================== CALLBACKS ====================
    
    public interface OnCartCallback {
        void onSuccess();
        void onFailure(Exception e);
    }
    
    public interface OnCartItemsCallback {
        void onSuccess(List<CartItem> items);
        void onFailure(Exception e);
    }
    
    public interface OnCountCallback {
        void onSuccess(int count);
    }
    
    public interface OnBooleanCallback {
        void onResult(boolean result);
    }
}
