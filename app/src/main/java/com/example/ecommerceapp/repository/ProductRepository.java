package com.example.ecommerceapp.repository;

import android.util.Log;

import com.example.ecommerceapp.models.Product;
import com.example.ecommerceapp.models.ProductImage;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ProductRepository - Handles all Firebase operations for Products
 * Replaces DatabaseHelper product methods
 */
public class ProductRepository extends BaseRepository {
    
    private static final String TAG = "ProductRepository";
    private static final String COLLECTION_PRODUCTS = "products";
    private static final String COLLECTION_CATEGORIES = "categories";
    private static final String SUBCOLLECTION_IMAGES = "images";
    
    // Singleton instance
    private static ProductRepository instance;
    
    private ProductRepository() {
        super();
    }
    
    public static synchronized ProductRepository getInstance() {
        if (instance == null) {
            instance = new ProductRepository();
        }
        return instance;
    }
    
    // ==================== PRODUCT CRUD ====================
    
    /**
     * Add new product
     */
    public void addProduct(Product product, OnProductCallback callback) {
        Map<String, Object> productData = productToMap(product);
        
        db.collection(COLLECTION_PRODUCTS)
            .add(productData)
            .addOnSuccessListener(docRef -> {
                product.setId(docRef.getId().hashCode());
                callback.onSuccess(product);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get product by ID
     */
    public void getProductById(String productId, OnProductCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    Product product = documentToProduct(doc);
                    // Load images
                    loadProductImages(doc.getId(), product, callback);
                } else {
                    callback.onFailure(new Exception("Product not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get all products
     */
    public void getAllProducts(OnProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    products.add(documentToProduct(doc));
                }
                callback.onSuccess(products);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get products by category
     */
    public void getProductsByCategory(String category, OnProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .whereEqualTo("category", category)
            .orderBy("rating", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    products.add(documentToProduct(doc));
                }
                callback.onSuccess(products);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Search products by name
     */
    public void searchProducts(String query, OnProductsCallback callback) {
        String lowerQuery = query.toLowerCase();
        
        db.collection(COLLECTION_PRODUCTS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    Product product = documentToProduct(doc);
                    String name = product.getName() != null ? product.getName().toLowerCase() : "";
                    String desc = product.getDescription() != null ? product.getDescription().toLowerCase() : "";
                    
                    if (name.contains(lowerQuery) || desc.contains(lowerQuery)) {
                        products.add(product);
                    }
                }
                callback.onSuccess(products);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get featured products
     */
    public void getFeaturedProducts(OnProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .whereEqualTo("isFeatured", true)
            .orderBy("rating", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    products.add(documentToProduct(doc));
                }
                callback.onSuccess(products);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get new products
     */
    public void getNewProducts(OnProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .whereEqualTo("isNew", true)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    products.add(documentToProduct(doc));
                }
                callback.onSuccess(products);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get hot products
     */
    public void getHotProducts(OnProductsCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .whereEqualTo("isHot", true)
            .orderBy("rating", Query.Direction.DESCENDING)
            .limit(10)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<Product> products = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    products.add(documentToProduct(doc));
                }
                callback.onSuccess(products);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Update product
     */
    public void updateProduct(String productId, Product product, OnProductCallback callback) {
        Map<String, Object> updates = productToMap(product);
        updates.put("updatedAt", System.currentTimeMillis());
        
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .update(updates)
            .addOnSuccessListener(aVoid -> callback.onSuccess(product))
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Delete product
     */
    public Task<Void> deleteProduct(String productId) {
        return db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .delete();
    }
    
    /**
     * Update product stock
     */
    public Task<Void> updateProductStock(String productId, int newStock) {
        Map<String, Object> update = new HashMap<>();
        update.put("stock", newStock);
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .update(update);
    }
    
    /**
     * Update product rating
     */
    public Task<Void> updateProductRating(String productId, double newRating) {
        Map<String, Object> update = new HashMap<>();
        update.put("rating", newRating);
        update.put("updatedAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .update(update);
    }
    
    // ==================== PRODUCT IMAGES ====================
    
    /**
     * Load product images from subcollection
     */
    private void loadProductImages(String productId, Product product, OnProductCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .collection(SUBCOLLECTION_IMAGES)
            .orderBy("displayOrder", Query.Direction.ASCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<ProductImage> images = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    ProductImage image = new ProductImage();
                    image.setId(doc.getId().hashCode());
                    image.setProductId(product.getId());
                    image.setImageUrl(doc.getString("imageUrl"));
                    
                    Long displayOrder = doc.getLong("displayOrder");
                    image.setDisplayOrder(displayOrder != null ? displayOrder.intValue() : 0);
                    
                    Boolean isPrimary = doc.getBoolean("isPrimary");
                    image.setPrimary(isPrimary != null && isPrimary);
                    
                    images.add(image);
                }
                product.setImages(images);
                callback.onSuccess(product);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Add product image with URL
     * NOTE: Firebase Storage is not used due to budget constraints
     * Images should be URLs (from assets or external sources)
     * 
     * @param productId Product ID
     * @param imageUrl Image URL string (e.g., "file:///android_asset/products/image.jpg")
     * @param displayOrder Display order
     * @param isPrimary Is primary image
     */
    public void addProductImageUrl(String productId, String imageUrl, int displayOrder, 
                                   boolean isPrimary, OnImageCallback callback) {
        Map<String, Object> imageData = new HashMap<>();
        imageData.put("imageUrl", imageUrl);
        imageData.put("displayOrder", displayOrder);
        imageData.put("isPrimary", isPrimary);
        imageData.put("createdAt", System.currentTimeMillis());
        
        db.collection(COLLECTION_PRODUCTS)
            .document(productId)
            .collection(SUBCOLLECTION_IMAGES)
            .add(imageData)
            .addOnSuccessListener(docRef -> callback.onSuccess(imageUrl))
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Delete product image
     */
    public Task<Void> deleteProductImage(String productId, String imageId) {
        return db.collection(COLLECTION_PRODUCTS)
                .document(productId)
                .collection(SUBCOLLECTION_IMAGES)
                .document(imageId)
                .delete();
    }
    
    // ==================== CATEGORIES ====================
    
    /**
     * Get all categories - Extract from existing products
     */
    public void getAllCategories(OnCategoriesCallback callback) {
        db.collection(COLLECTION_PRODUCTS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                // Use LinkedHashSet to maintain order and avoid duplicates
                java.util.Set<String> categorySet = new java.util.LinkedHashSet<>();
                
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    String category = doc.getString("category");
                    if (category != null && !category.trim().isEmpty()) {
                        categorySet.add(category.trim());
                    }
                }
                
                // Convert to sorted list
                List<String> categories = new ArrayList<>(categorySet);
                java.util.Collections.sort(categories);
                
                Log.d(TAG, "Found " + categories.size() + " unique categories from products");
                callback.onSuccess(categories);
            })
            .addOnFailureListener(e -> {
                Log.e(TAG, "Failed to get categories", e);
                callback.onFailure(e);
            });
    }
    
    /**
     * Add category
     */
    public Task<DocumentReference> addCategory(String categoryName) {
        Map<String, Object> categoryData = new HashMap<>();
        categoryData.put("name", categoryName);
        categoryData.put("createdAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_CATEGORIES).add(categoryData);
    }
    
    /**
     * Delete category
     */
    public Task<Void> deleteCategory(String categoryId) {
        return db.collection(COLLECTION_CATEGORIES)
                .document(categoryId)
                .delete();
    }
    
    // ==================== HELPER METHODS ====================
    
    /**
     * Convert Product to Map for Firestore
     */
    private Map<String, Object> productToMap(Product product) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", product.getName());
        data.put("description", product.getDescription());
        data.put("price", product.getPrice());
        data.put("category", product.getCategory());
        data.put("stock", product.getStock());
        data.put("imageUrl", product.getImageUrl());
        data.put("rating", product.getRating());
        data.put("sku", product.getSku());
        data.put("warranty", product.getWarranty());
        data.put("discount", product.getDiscount());
        data.put("isNew", product.isNew());
        data.put("isHot", product.isHot());
        data.put("isFeatured", product.isFeatured());
        data.put("createdAt", System.currentTimeMillis());
        
        return data;
    }
    
    /**
     * Convert Firestore DocumentSnapshot to Product
     */
    private Product documentToProduct(DocumentSnapshot doc) {
        Product product = new Product();
        product.setDocumentId(doc.getId()); // Set Firestore document ID
        product.setId(doc.getId().hashCode()); // Keep for backward compatibility
        product.setName(doc.getString("name"));
        product.setDescription(doc.getString("description"));
        
        Double price = doc.getDouble("price");
        product.setPrice(price != null ? price : 0.0);
        
        product.setCategory(doc.getString("category"));
        
        Long stock = doc.getLong("stock");
        product.setStock(stock != null ? stock.intValue() : 0);
        
        product.setImageUrl(doc.getString("imageUrl"));
        
        Double rating = doc.getDouble("rating");
        product.setRating(rating != null ? rating : 0.0);
        
        product.setSku(doc.getString("sku"));
        product.setWarranty(doc.getString("warranty"));
        
        Double discount = doc.getDouble("discount");
        product.setDiscount(discount != null ? discount : 0.0);
        
        Boolean isNew = doc.getBoolean("isNew");
        product.setNew(isNew != null && isNew);
        
        Boolean isHot = doc.getBoolean("isHot");
        product.setHot(isHot != null && isHot);
        
        Boolean isFeatured = doc.getBoolean("isFeatured");
        product.setFeatured(isFeatured != null && isFeatured);
        
        return product;
    }
    
    // ==================== CALLBACKS ====================
    
    public interface OnProductCallback {
        void onSuccess(Product product);
        void onFailure(Exception e);
    }
    
    public interface OnProductsCallback {
        void onSuccess(List<Product> products);
        void onFailure(Exception e);
    }
    
    public interface OnCategoriesCallback {
        void onSuccess(List<String> categories);
        void onFailure(Exception e);
    }
    
    public interface OnImageCallback {
        void onSuccess(String imageUrl);
        void onFailure(Exception e);
    }
    
    public interface OnImagesCallback {
        void onSuccess(List<com.example.ecommerceapp.models.ProductImage> images);
        void onFailure(String error);
    }
    
    /**
     * Get product images - placeholder method
     * For now returns empty list since we're using assets
     */
    public void getProductImages(String productId, OnImagesCallback callback) {
        // TODO: Implement if storing images in Firestore
        callback.onSuccess(new ArrayList<>());
    }
}
