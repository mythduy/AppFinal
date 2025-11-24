package com.example.ecommerceapp.repository;

import com.example.ecommerceapp.models.Order;
import com.example.ecommerceapp.models.OrderItem;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OrderRepository - Handles all Firebase operations for Orders
 * Replaces DatabaseHelper order methods
 */
public class OrderRepository extends BaseRepository {
    
    private static final String TAG = "OrderRepository";
    private static final String COLLECTION_ORDERS = "orders";
    private static final String SUBCOLLECTION_ITEMS = "items";
    
    // Singleton instance
    private static OrderRepository instance;
    
    private OrderRepository() {
        super();
    }
    
    public static synchronized OrderRepository getInstance() {
        if (instance == null) {
            instance = new OrderRepository();
        }
        return instance;
    }
    
    // ==================== ORDER CRUD ====================
    
    /**
     * Create new order
     */
    public void createOrder(String userId, double totalAmount, String shippingAddress, 
                           String paymentMethod, List<OrderItem> orderItems, 
                           OnOrderCallback callback) {
        // Create order document
        Map<String, Object> orderData = new HashMap<>();
        orderData.put("userId", userId);
        orderData.put("orderDate", System.currentTimeMillis());
        orderData.put("totalAmount", totalAmount);
        orderData.put("status", Order.STATUS_PENDING);
        orderData.put("shippingAddress", shippingAddress);
        orderData.put("paymentMethod", paymentMethod);
        orderData.put("createdAt", System.currentTimeMillis());
        orderData.put("updatedAt", System.currentTimeMillis());
        
        db.collection(COLLECTION_ORDERS)
            .add(orderData)
            .addOnSuccessListener(docRef -> {
                String orderId = docRef.getId();
                
                // Add order items as subcollection
                for (OrderItem item : orderItems) {
                    Map<String, Object> itemData = new HashMap<>();
                    itemData.put("productId", item.getProductId());
                    itemData.put("quantity", item.getQuantity());
                    itemData.put("price", item.getPrice());
                    itemData.put("productName", item.getProductName());
                    itemData.put("createdAt", System.currentTimeMillis());
                    
                    docRef.collection(SUBCOLLECTION_ITEMS).add(itemData);
                }
                
                // Return created order
                Order order = new Order();
                order.setId(orderId.hashCode());
                order.setUserId(userId);  // Use String userId directly
                order.setTotalAmount(totalAmount);
                order.setStatus(Order.STATUS_PENDING);
                order.setShippingAddress(shippingAddress);
                order.setPaymentMethod(paymentMethod);
                
                callback.onSuccess(order);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get order by ID
     */
    public void getOrderById(String orderId, OnOrderCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .document(orderId)
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    Order order = documentToOrder(doc);
                    callback.onSuccess(order);
                } else {
                    callback.onFailure(new Exception("Order not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get all orders for user
     */
    public void getUserOrders(String userId, OnOrdersCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("userId", userId)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Order> orders = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    orders.add(documentToOrder(doc));
                }
                callback.onSuccess(orders);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get all orders (for admin)
     */
    public void getAllOrders(OnOrdersCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Order> orders = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    orders.add(documentToOrder(doc));
                }
                callback.onSuccess(orders);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get orders by status (for admin)
     */
    public void getOrdersByStatus(String status, OnOrdersCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("status", status)
            .orderBy("orderDate", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Order> orders = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    orders.add(documentToOrder(doc));
                }
                callback.onSuccess(orders);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get order items
     */
    public void getOrderItems(String orderId, OnOrderItemsCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .document(orderId)
            .collection(SUBCOLLECTION_ITEMS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<OrderItem> items = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    OrderItem item = new OrderItem();
                    item.setId(doc.getId().hashCode());
                    item.setOrderId(orderId.hashCode());
                    
                    Long productId = doc.getLong("productId");
                    item.setProductId(productId != null ? productId.intValue() : 0);
                    
                    Long quantity = doc.getLong("quantity");
                    item.setQuantity(quantity != null ? quantity.intValue() : 0);
                    
                    Double price = doc.getDouble("price");
                    item.setPrice(price != null ? price : 0.0);
                    
                    item.setProductName(doc.getString("productName"));
                    
                    items.add(item);
                }
                callback.onSuccess(items);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Update order status
     */
    public Task<Void> updateOrderStatus(String orderId, String newStatus) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", newStatus);
        update.put("updatedAt", System.currentTimeMillis());
        
        // Add timestamp for status changes
        switch (newStatus) {
            case Order.STATUS_CONFIRMED:
                update.put("confirmedAt", System.currentTimeMillis());
                break;
            case Order.STATUS_SHIPPING:
                update.put("shippedAt", System.currentTimeMillis());
                break;
            case Order.STATUS_COMPLETED:
                update.put("completedAt", System.currentTimeMillis());
                break;
            case Order.STATUS_CANCELLED:
                update.put("cancelledAt", System.currentTimeMillis());
                break;
        }
        
        return db.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(update);
    }
    
    /**
     * Cancel order
     */
    public Task<Void> cancelOrder(String orderId, String reason) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", Order.STATUS_CANCELLED);
        update.put("cancelledReason", reason);
        update.put("cancelledAt", System.currentTimeMillis());
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(update);
    }
    
    /**
     * Cancel order with callback (for UI usage)
     */
    public void cancelOrderWithCallback(String orderId, String reason, OnCancelCallback callback) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", Order.STATUS_CANCELLED);
        update.put("cancelledReason", reason);
        update.put("cancelledAt", System.currentTimeMillis());
        update.put("updatedAt", System.currentTimeMillis());
        
        db.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(update)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Update shipping info (for admin)
     */
    public Task<Void> updateShippingInfo(String orderId, String shipperName, 
                                         String shipperPhone, String trackingCode) {
        Map<String, Object> update = new HashMap<>();
        update.put("shipperName", shipperName);
        update.put("shipperPhone", shipperPhone);
        update.put("trackingCode", trackingCode);
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(update);
    }
    
    /**
     * Update admin notes
     */
    public Task<Void> updateAdminNotes(String orderId, String notes) {
        Map<String, Object> update = new HashMap<>();
        update.put("adminNotes", notes);
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(update);
    }
    
    /**
     * Delete order (for admin)
     */
    public Task<Void> deleteOrder(String orderId) {
        return db.collection(COLLECTION_ORDERS)
                .document(orderId)
                .delete();
    }
    
    /**
     * Get order count by status
     */
    public void getOrderCountByStatus(String status, OnCountCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("status", status)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                callback.onSuccess(querySnapshot.size());
            })
            .addOnFailureListener(e -> callback.onSuccess(0));
    }
    
    /**
     * Get total revenue (for admin dashboard)
     */
    public void getTotalRevenue(OnRevenueCallback callback) {
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("status", Order.STATUS_COMPLETED)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                double totalRevenue = 0.0;
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Double amount = doc.getDouble("totalAmount");
                    if (amount != null) {
                        totalRevenue += amount;
                    }
                }
                callback.onSuccess(totalRevenue);
            })
            .addOnFailureListener(e -> callback.onSuccess(0.0));
    }
    
    // ==================== HELPER METHODS ====================
    
    /**
     * Convert Firestore DocumentSnapshot to Order
     */
    private Order documentToOrder(DocumentSnapshot doc) {
        Order order = new Order();
        order.setId(doc.getId().hashCode());
        
        String userId = doc.getString("userId");
        order.setUserId(userId);  // Use String userId directly
        
        Long orderDate = doc.getLong("orderDate");
        order.setOrderDate(orderDate != null ? String.valueOf(orderDate) : "");
        
        Double totalAmount = doc.getDouble("totalAmount");
        order.setTotalAmount(totalAmount != null ? totalAmount : 0.0);
        
        order.setStatus(doc.getString("status"));
        order.setShippingAddress(doc.getString("shippingAddress"));
        order.setPaymentMethod(doc.getString("paymentMethod"));
        order.setShipperName(doc.getString("shipperName"));
        order.setShipperPhone(doc.getString("shipperPhone"));
        order.setTrackingCode(doc.getString("trackingCode"));
        order.setCancelledReason(doc.getString("cancelledReason"));
        order.setAdminNotes(doc.getString("adminNotes"));
        
        Long confirmedAt = doc.getLong("confirmedAt");
        order.setConfirmedAt(confirmedAt != null ? String.valueOf(confirmedAt) : null);
        
        Long shippedAt = doc.getLong("shippedAt");
        order.setShippedAt(shippedAt != null ? String.valueOf(shippedAt) : null);
        
        Long completedAt = doc.getLong("completedAt");
        order.setCompletedAt(completedAt != null ? String.valueOf(completedAt) : null);
        
        Long cancelledAt = doc.getLong("cancelledAt");
        order.setCancelledAt(cancelledAt != null ? String.valueOf(cancelledAt) : null);
        
        return order;
    }
    
    /**
     * Check if user has purchased a specific product
     */
    public void hasUserPurchasedProduct(String productId, OnCheckCallback callback) {
        if (getCurrentUserId() == null) {
            callback.onResult(false);
            return;
        }
        
        db.collection(COLLECTION_ORDERS)
            .whereEqualTo("userId", getCurrentUserId())
            .whereEqualTo("status", "delivered")
            .get()
            .addOnSuccessListener(querySnapshot -> {
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    // Check order items
                    doc.getReference().collection(SUBCOLLECTION_ITEMS)
                        .whereEqualTo("productId", Integer.parseInt(productId))
                        .get()
                        .addOnSuccessListener(itemsSnapshot -> {
                            if (!itemsSnapshot.isEmpty()) {
                                callback.onResult(true);
                            }
                        });
                }
                // If no match found in all orders
                callback.onResult(false);
            })
            .addOnFailureListener(e -> callback.onResult(false));
    }
    
    /**
     * Get total sold count for a product
     */
    public void getProductSoldCount(String productId, OnSoldCountCallback callback) {
        db.collectionGroup(SUBCOLLECTION_ITEMS)
            .whereEqualTo("productId", Integer.parseInt(productId))
            .get()
            .addOnSuccessListener(querySnapshot -> {
                int totalSold = 0;
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Long quantity = doc.getLong("quantity");
                    if (quantity != null) {
                        totalSold += quantity.intValue();
                    }
                }
                callback.onResult(totalSold);
            })
            .addOnFailureListener(e -> callback.onResult(0));
    }
    
    // ==================== CALLBACKS ====================
    
    public interface OnCheckCallback {
        void onResult(boolean result);
        void onFailure(String error);
    }
    
    public interface OnSoldCountCallback {
        void onResult(int count);
    }
    
    public interface OnOrderCallback {
        void onSuccess(Order order);
        void onFailure(Exception e);
    }
    
    public interface OnOrdersCallback {
        void onSuccess(List<Order> orders);
        void onFailure(Exception e);
    }
    
    public interface OnOrderItemsCallback {
        void onSuccess(List<OrderItem> items);
        void onFailure(Exception e);
    }
    
    public interface OnCountCallback {
        void onSuccess(int count);
    }
    
    public interface OnRevenueCallback {
        void onSuccess(double revenue);
    }
    
    public interface OnCancelCallback {
        void onSuccess();
        void onFailure(Exception e);
    }
}
