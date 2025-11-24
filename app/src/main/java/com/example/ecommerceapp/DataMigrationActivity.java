package com.example.ecommerceapp;

import android.app.ProgressDialog;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import android.widget.TextView;

/**
 * Activity to migrate data from SQLite to Firestore
 * Run this ONCE after setting up Firebase
 */
public class DataMigrationActivity extends AppCompatActivity {
    private MaterialButton btnMigrateProducts, btnMigrateCategories, btnMigrateAll;
    private MaterialButton btnCheckData, btnClearFirestore;
    private TextView tvStatus;
    private DataMigrationHelper migrationHelper;
    private ProgressDialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_data_migration);

        migrationHelper = new DataMigrationHelper(this);
        
        initViews();
        setupClickListeners();
        checkFirestoreData();
    }

    private void initViews() {
        btnMigrateProducts = findViewById(R.id.btnMigrateProducts);
        btnMigrateCategories = findViewById(R.id.btnMigrateCategories);
        btnMigrateAll = findViewById(R.id.btnMigrateAll);
        btnCheckData = findViewById(R.id.btnCheckData);
        btnClearFirestore = findViewById(R.id.btnClearFirestore);
        tvStatus = findViewById(R.id.tvStatus);

        // Disable category migration (Category model doesn't exist)
        btnMigrateCategories.setEnabled(false);
        btnMigrateCategories.setAlpha(0.5f);

        progressDialog = new ProgressDialog(this);
        progressDialog.setMessage("Đang migrate dữ liệu...");
        progressDialog.setCancelable(false);
    }

    private void setupClickListeners() {
        btnMigrateProducts.setOnClickListener(v -> showConfirmDialog(
            "Migrate Sản Phẩm",
            "Bạn có chắc muốn migrate tất cả sản phẩm từ SQLite sang Firestore?",
            this::migrateProducts
        ));

        btnMigrateCategories.setOnClickListener(v -> 
            Toast.makeText(this, "Chức năng này không khả dụng (Category model không tồn tại)", Toast.LENGTH_SHORT).show()
        );

        btnMigrateAll.setOnClickListener(v -> showConfirmDialog(
            "Migrate Tất Cả",
            "Bạn có chắc muốn migrate dữ liệu từ SQLite sang Firestore?\n\n" +
            "Sẽ migrate: Sản phẩm",
            this::migrateAll
        ));

        btnCheckData.setOnClickListener(v -> checkFirestoreData());

        btnClearFirestore.setOnClickListener(v -> showConfirmDialog(
            "⚠️ XÓA DỮ LIỆU",
            "CẢNH BÁO: Thao tác này sẽ XÓA TẤT CẢ dữ liệu trong Firestore!\n\n" +
            "Bạn có chắc chắn muốn tiếp tục?",
            this::clearFirestore
        ));
    }

    private void showConfirmDialog(String title, String message, Runnable action) {
        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Xác nhận", (dialog, which) -> action.run())
            .setNegativeButton("Hủy", null)
            .show();
    }

    private void migrateProducts() {
        progressDialog.show();
        updateStatus("Đang migrate sản phẩm...");

        migrationHelper.migrateProducts(new DataMigrationHelper.OnMigrationCallback() {
            @Override
            public void onProgress(String message, int current, int total) {
                runOnUiThread(() -> {
                    progressDialog.setMessage(message + "\n(" + current + "/" + total + ")");
                    updateStatus(message);
                });
            }

            @Override
            public void onComplete(int successCount, int failCount) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    String result = "✅ Hoàn thành!\n\n" +
                                  "Thành công: " + successCount + " sản phẩm\n" +
                                  "Thất bại: " + failCount + " sản phẩm";
                    updateStatus(result);
                    
                    new AlertDialog.Builder(DataMigrationActivity.this)
                        .setTitle("Migration Hoàn Tất")
                        .setMessage(result)
                        .setPositiveButton("OK", null)
                        .show();
                    
                    checkFirestoreData();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    updateStatus("❌ Lỗi: " + error);
                    Toast.makeText(DataMigrationActivity.this, error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void migrateCategories() {
        progressDialog.show();
        updateStatus("Đang migrate danh mục...");

        migrationHelper.migrateCategories(new DataMigrationHelper.OnMigrationCallback() {
            @Override
            public void onProgress(String message, int current, int total) {
                runOnUiThread(() -> {
                    progressDialog.setMessage(message + "\n(" + current + "/" + total + ")");
                    updateStatus(message);
                });
            }

            @Override
            public void onComplete(int successCount, int failCount) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    String result = "✅ Hoàn thành!\n\n" +
                                  "Thành công: " + successCount + " danh mục\n" +
                                  "Thất bại: " + failCount + " danh mục";
                    updateStatus(result);
                    
                    new AlertDialog.Builder(DataMigrationActivity.this)
                        .setTitle("Migration Hoàn Tất")
                        .setMessage(result)
                        .setPositiveButton("OK", null)
                        .show();
                    
                    checkFirestoreData();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    updateStatus("❌ Lỗi: " + error);
                    Toast.makeText(DataMigrationActivity.this, error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void migrateAll() {
        progressDialog.show();
        updateStatus("Đang migrate tất cả dữ liệu...");

        // Only migrate products (Category model doesn't exist)
        migrationHelper.migrateProducts(new DataMigrationHelper.OnMigrationCallback() {
            @Override
            public void onProgress(String message, int current, int total) {
                runOnUiThread(() -> {
                    progressDialog.setMessage(message + "\n(" + current + "/" + total + ")");
                    updateStatus(message);
                });
            }

            @Override
            public void onComplete(int successCount, int failCount) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    String result = "✅ Migration Hoàn Tất!\n\n" +
                                  "Sản phẩm - Thành công: " + successCount + ", Thất bại: " + failCount;
                    updateStatus(result);
                    
                    new AlertDialog.Builder(DataMigrationActivity.this)
                        .setTitle("🎉 Migration Thành Công")
                        .setMessage(result)
                        .setPositiveButton("OK", null)
                        .show();
                    
                    checkFirestoreData();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    updateStatus("❌ Lỗi: " + error);
                    Toast.makeText(DataMigrationActivity.this, error, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void checkFirestoreData() {
        updateStatus("Đang kiểm tra dữ liệu Firestore...");

        migrationHelper.checkFirestoreData(new DataMigrationHelper.OnDataCheckCallback() {
            @Override
            public void onResult(boolean hasProducts) {
                runOnUiThread(() -> {
                    String status = "📊 Trạng thái Firestore:\n\n";
                    status += hasProducts ? "✅ Có sản phẩm\n" : "❌ Chưa có sản phẩm\n";
                    
                    if (!hasProducts) {
                        status += "\n⚠️ Firestore chưa có sản phẩm. Hãy migrate dữ liệu!";
                    }
                    
                    updateStatus(status);
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    updateStatus("❌ Lỗi kiểm tra: " + error);
                    Toast.makeText(DataMigrationActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void clearFirestore() {
        progressDialog.setMessage("Đang xóa dữ liệu...");
        progressDialog.show();
        updateStatus("Đang xóa dữ liệu Firestore...");

        migrationHelper.clearFirestoreData(new DataMigrationHelper.OnClearCallback() {
            @Override
            public void onComplete(int deletedCount) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    String message = "✅ Đã xóa " + deletedCount + " documents";
                    updateStatus(message);
                    Toast.makeText(DataMigrationActivity.this, message, Toast.LENGTH_SHORT).show();
                    checkFirestoreData();
                });
            }

            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    progressDialog.dismiss();
                    updateStatus("❌ Lỗi: " + error);
                    Toast.makeText(DataMigrationActivity.this, error, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private void updateStatus(String message) {
        tvStatus.setText(message);
    }
}
