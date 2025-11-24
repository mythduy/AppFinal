package com.example.ecommerceapp;

import android.content.Context;
import android.util.Log;
import com.example.ecommerceapp.database.DatabaseHelper;
import com.example.ecommerceapp.models.Product;
import com.example.ecommerceapp.repository.ProductRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Helper class to migrate data from SQLite to Firestore
 * Run this ONCE after setting up Firebase
 */
public class DataMigrationHelper {
    private static final String TAG = "DataMigration";
    private Context context;
    private DatabaseHelper dbHelper;
    private ProductRepository productRepository;
    private FirebaseFirestore db;
    private FirebaseAuth auth;

    public interface OnMigrationCallback {
        void onProgress(String message, int current, int total);
        void onComplete(int successCount, int failCount);
        void onError(String error);
    }

    public DataMigrationHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
        this.productRepository = ProductRepository.getInstance();
        this.db = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }

    /**
     * Migrate all products from SQLite to Firestore
     */
    public void migrateProducts(OnMigrationCallback callback) {
        // First, ensure user is authenticated (anonymous)
        if (auth.getCurrentUser() == null) {
            Log.d(TAG, "No user authenticated, signing in anonymously...");
            auth.signInAnonymously()
                .addOnSuccessListener(authResult -> {
                    Log.d(TAG, "Anonymous auth successful, starting migration...");
                    performProductMigration(callback);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Anonymous auth failed", e);
                    callback.onError("Lỗi xác thực Firebase: " + e.getMessage());
                });
        } else {
            Log.d(TAG, "User already authenticated, starting migration...");
            performProductMigration(callback);
        }
    }

    /**
     * Perform the actual product migration
     */
    private void performProductMigration(OnMigrationCallback callback) {
        new Thread(() -> {
            try {
                Log.d(TAG, "Starting product migration...");
                callback.onProgress("Đang kiểm tra dữ liệu...", 0, 100);
                
                // Step 1: Get all products from SQLite
                List<Product> products = dbHelper.getAllProducts();
                
                if (products.isEmpty()) {
                    callback.onError("Không có sản phẩm nào trong SQLite để migrate");
                    return;
                }

                Log.d(TAG, "Found " + products.size() + " products in SQLite");
                
                // Step 2: Check existing products in Firestore to avoid duplicates
                callback.onProgress("Kiểm tra sản phẩm trùng lặp...", 0, products.size());
                
                db.collection("products")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        // Get existing product names to check for duplicates
                        java.util.Set<String> existingProducts = new java.util.HashSet<>();
                        querySnapshot.forEach(doc -> {
                            String name = doc.getString("name");
                            if (name != null) {
                                existingProducts.add(name.toLowerCase().trim());
                            }
                        });
                        
                        Log.d(TAG, "Found " + existingProducts.size() + " existing products in Firestore");
                        
                        // Step 3: Filter out duplicates
                        List<Product> productsToMigrate = new java.util.ArrayList<>();
                        for (Product product : products) {
                            if (!existingProducts.contains(product.getName().toLowerCase().trim())) {
                                productsToMigrate.add(product);
                            } else {
                                Log.d(TAG, "Skipping duplicate: " + product.getName());
                            }
                        }
                        
                        if (productsToMigrate.isEmpty()) {
                            callback.onComplete(0, 0);
                            Log.d(TAG, "No new products to migrate (all exist in Firestore)");
                            return;
                        }
                        
                        Log.d(TAG, "Migrating " + productsToMigrate.size() + " new products");
                        callback.onProgress("Bắt đầu migrate " + productsToMigrate.size() + " sản phẩm mới...", 0, productsToMigrate.size());
                        
                        // Step 4: Migrate products
                        AtomicInteger successCount = new AtomicInteger(0);
                        AtomicInteger failCount = new AtomicInteger(0);
                        AtomicInteger completedCount = new AtomicInteger(0);
                        
                        for (Product product : productsToMigrate) {
                            // Validate product data
                            if (!isValidProduct(product)) {
                                Log.e(TAG, "Invalid product data: " + product.getName());
                                int fail = failCount.incrementAndGet();
                                int completed = completedCount.incrementAndGet();
                                if (completed == productsToMigrate.size()) {
                                    callback.onComplete(successCount.get(), fail);
                                }
                                continue;
                            }
                            
                            // Create product data map with all fields
                            Map<String, Object> productData = createProductData(product);
                            
                            // Add to Firestore with proper error handling
                            db.collection("products")
                                .add(productData)
                                .addOnSuccessListener(docRef -> {
                                    int success = successCount.incrementAndGet();
                                    int completed = completedCount.incrementAndGet();
                                    Log.d(TAG, "✅ Migrated: " + product.getName() + " [" + completed + "/" + productsToMigrate.size() + "]");
                                    callback.onProgress("✅ " + product.getName(), completed, productsToMigrate.size());

                                    if (completed == productsToMigrate.size()) {
                                        callback.onComplete(success, failCount.get());
                                    }
                                })
                                .addOnFailureListener(e -> {
                                    int fail = failCount.incrementAndGet();
                                    int completed = completedCount.incrementAndGet();
                                    Log.e(TAG, "❌ Failed: " + product.getName() + " - " + e.getMessage(), e);

                                    if (completed == productsToMigrate.size()) {
                                        callback.onComplete(successCount.get(), fail);
                                    }
                                });
                            
                            // Small delay to avoid overwhelming Firestore
                            try {
                                Thread.sleep(150);
                            } catch (InterruptedException ie) {
                                Log.w(TAG, "Sleep interrupted", ie);
                            }
                        }
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Failed to query existing products", e);
                        callback.onError("Lỗi kiểm tra dữ liệu: " + e.getMessage());
                    });

            } catch (Exception e) {
                Log.e(TAG, "Migration error", e);
                callback.onError("Lỗi migration: " + e.getMessage());
            }
        }).start();
    }
    
    /**
     * Validate product data before migration
     */
    private boolean isValidProduct(Product product) {
        if (product == null) return false;
        if (product.getName() == null || product.getName().trim().isEmpty()) return false;
        if (product.getPrice() < 0) return false;
        if (product.getStock() < 0) return false;
        return true;
    }
    
    /**
     * Create product data map with all fields
     */
    private Map<String, Object> createProductData(Product product) {
        Map<String, Object> data = new HashMap<>();
        data.put("name", product.getName() != null ? product.getName().trim() : "");
        data.put("description", product.getDescription() != null ? product.getDescription() : "");
        data.put("price", product.getPrice());
        data.put("category", product.getCategory() != null ? product.getCategory() : "Khác");
        data.put("imageUrl", product.getImageUrl() != null ? product.getImageUrl() : "");
        data.put("stock", product.getStock());
        data.put("rating", product.getRating());
        data.put("discount", product.getDiscount());
        data.put("featured", product.isFeatured());
        data.put("isNew", product.isNew());
        data.put("isHot", product.isHot());
        data.put("sku", product.getSku() != null ? product.getSku() : "");
        data.put("warranty", product.getWarranty() != null ? product.getWarranty() : "");
        data.put("createdAt", System.currentTimeMillis());
        data.put("updatedAt", System.currentTimeMillis());
        return data;
    }

    /**
     * Migrate categories - Placeholder (Category model not implemented)
     */
    public void migrateCategories(OnMigrationCallback callback) {
        callback.onError("Category migration chưa được implement (Category model không tồn tại)");
    }

    /**
     * Check if Firestore already has data
     */
    public void checkFirestoreData(OnDataCheckCallback callback) {
        db.collection("products")
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                boolean hasProducts = !querySnapshot.isEmpty();
                callback.onResult(hasProducts);
            })
            .addOnFailureListener(e -> callback.onError("Lỗi kiểm tra products: " + e.getMessage()));
    }

    public interface OnDataCheckCallback {
        void onResult(boolean hasProducts);
        void onError(String error);
    }

    /**
     * Clear all Firestore data (use with caution!)
     */
    public void clearFirestoreData(OnClearCallback callback) {
        new Thread(() -> {
            try {
                // Clear products
                db.collection("products")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        AtomicInteger deleteCount = new AtomicInteger(0);
                        int total = querySnapshot.size();

                        if (total == 0) {
                            callback.onComplete(0);
                            return;
                        }

                        querySnapshot.forEach(doc -> {
                            doc.getReference().delete()
                                .addOnSuccessListener(aVoid -> {
                                    int count = deleteCount.incrementAndGet();
                                    if (count == total) {
                                        callback.onComplete(count);
                                    }
                                });
                        });
                    })
                    .addOnFailureListener(e -> callback.onError("Lỗi xóa dữ liệu: " + e.getMessage()));

            } catch (Exception e) {
                callback.onError("Lỗi: " + e.getMessage());
            }
        }).start();
    }

    public interface OnClearCallback {
        void onComplete(int deletedCount);
        void onError(String error);
    }
}
