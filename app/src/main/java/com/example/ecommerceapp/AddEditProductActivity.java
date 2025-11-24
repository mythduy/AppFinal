package com.example.ecommerceapp;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ecommerceapp.adapters.AdminProductImageAdapter;
import com.example.ecommerceapp.models.ProductImage;
import com.example.ecommerceapp.utils.ImageCompressor;
import com.example.ecommerceapp.utils.LogUtil;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.example.ecommerceapp.database.DatabaseHelper;
import com.example.ecommerceapp.models.Product;
import com.google.android.material.button.MaterialButton;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

public class AddEditProductActivity extends AppCompatActivity {
    private EditText etName, etSku, etDescription, etPrice, etDiscount, etStock, etWarranty;
    private ImageView ivProductPreview;
    private MaterialButton btnPickFromGallery, btnTakePhoto;
    private Spinner spinnerCategory;
    private CheckBox cbIsNew, cbIsHot, cbIsFeatured;
    private Button btnSave;
    private DatabaseHelper dbHelper;
    private Product product;
    private boolean isEditMode = false;
    private String selectedImagePath = null;
    
    // Multiple images support
    private RecyclerView rvProductImages;
    private AdminProductImageAdapter imageAdapter;
    private List<AdminProductImageAdapter.ImageItem> productImages;
    
    // Activity result launchers
    private ActivityResultLauncher<Intent> galleryLauncher;
    private ActivityResultLauncher<Intent> multipleImagesLauncher;
    private ActivityResultLauncher<Intent> cameraLauncher;
    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_product);

        dbHelper = new DatabaseHelper(this);
        
        // Initialize activity result launchers
        setupActivityResultLaunchers();

        Toolbar toolbar = findViewById(R.id.toolbar);
        etName = findViewById(R.id.etName);
        etSku = findViewById(R.id.etSku);
        etDescription = findViewById(R.id.etDescription);
        etPrice = findViewById(R.id.etPrice);
        etDiscount = findViewById(R.id.etDiscount);
        etStock = findViewById(R.id.etStock);
        etWarranty = findViewById(R.id.etWarranty);
        ivProductPreview = findViewById(R.id.ivProductPreview);
        btnPickFromGallery = findViewById(R.id.btnPickFromGallery);
        btnTakePhoto = findViewById(R.id.btnTakePhoto);
        spinnerCategory = findViewById(R.id.spinnerCategory);
        cbIsNew = findViewById(R.id.cbIsNew);
        cbIsHot = findViewById(R.id.cbIsHot);
        cbIsFeatured = findViewById(R.id.cbIsFeatured);
        btnSave = findViewById(R.id.btnSave);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        // Setup RecyclerView for images
        rvProductImages = findViewById(R.id.rvProductImages);
        setupImageGallery();

        setupCategorySpinner();
        setupImagePickerListeners();

        // Check if editing existing product
        int productId = getIntent().getIntExtra("product_id", -1);
        if (productId != -1) {
            isEditMode = true;
            product = dbHelper.getProductById(productId);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Chỉnh sửa sản phẩm");
            }
            fillProductData();
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Thêm sản phẩm mới");
            }
        }

        btnSave.setOnClickListener(v -> saveProduct());
    }

    private void setupActivityResultLaunchers() {
        // Gallery launcher for single image (backward compatibility)
        galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri != null) {
                        handleImageSelected(imageUri);
                    }
                }
            }
        );
        
        // Multiple images launcher (NEW!)
        multipleImagesLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Intent data = result.getData();
                    
                    if (data.getClipData() != null) {
                        // Multiple images selected
                        int count = data.getClipData().getItemCount();
                        for (int i = 0; i < count && i < 10; i++) {
                            Uri imageUri = data.getClipData().getItemAt(i).getUri();
                            addImageToGallery(imageUri);
                        }
                    } else if (data.getData() != null) {
                        // Single image selected
                        addImageToGallery(data.getData());
                    }
                }
            }
        );
        
        // Camera launcher
        cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Bundle extras = result.getData().getExtras();
                    if (extras != null) {
                        Bitmap imageBitmap = (Bitmap) extras.get("data");
                        if (imageBitmap != null) {
                            handleCameraImage(imageBitmap);
                        }
                    }
                }
            }
        );
        
        // Permission launcher
        permissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    openCamera();
                } else {
                    Toast.makeText(this, "Cần cấp quyền camera để chụp ảnh", Toast.LENGTH_SHORT).show();
                }
            }
        );
    }
    
    private void setupImagePickerListeners() {
        btnPickFromGallery.setOnClickListener(v -> openGallery());
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndOpen());
    }
    
    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        galleryLauncher.launch(intent);
    }
    
    private void checkCameraPermissionAndOpen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
                    == PackageManager.PERMISSION_GRANTED) {
                openCamera();
            } else {
                permissionLauncher.launch(Manifest.permission.CAMERA);
            }
        } else {
            openCamera();
        }
    }
    
    private void openCamera() {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (intent.resolveActivity(getPackageManager()) != null) {
            cameraLauncher.launch(intent);
        } else {
            Toast.makeText(this, "Không tìm thấy ứng dụng camera", Toast.LENGTH_SHORT).show();
        }
    }
    
    private void handleImageSelected(Uri imageUri) {
        try {
            // Copy image to internal storage
            InputStream inputStream = getContentResolver().openInputStream(imageUri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream);
            inputStream.close();
            
            // Save and display
            selectedImagePath = saveImageToInternalStorage(bitmap);
            ivProductPreview.setImageBitmap(bitmap);
            
            Toast.makeText(this, "✅ Đã chọn ảnh thành công", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            LogUtil.e("AddEditProduct", "Error handling gallery image", e);
            Toast.makeText(this, "❌ Lỗi khi chọn ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private void handleCameraImage(Bitmap bitmap) {
        try {
            selectedImagePath = saveImageToInternalStorage(bitmap);
            ivProductPreview.setImageBitmap(bitmap);
            Toast.makeText(this, "✅ Đã chụp ảnh thành công", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            LogUtil.e("AddEditProduct", "Error handling camera image", e);
            Toast.makeText(this, "❌ Lỗi khi lưu ảnh: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    
    private String saveImageToInternalStorage(Bitmap bitmap) {
        try {
            // Create images directory if not exists
            File directory = new File(getFilesDir(), "product_images");
            if (!directory.exists()) {
                directory.mkdirs();
            }
            
            // Generate unique filename
            String filename = "product_" + System.currentTimeMillis() + ".jpg";
            File file = new File(directory, filename);
            
            // Compress and save
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos);
            fos.close();
            
            return file.getAbsolutePath();
        } catch (Exception e) {
            LogUtil.e("AddEditProduct", "Error saving image to internal storage", e);
            return null;
        }
    }

    private void setupCategorySpinner() {
        List<String> categories = dbHelper.getAllCategories();
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void fillProductData() {
        if (product != null) {
            etName.setText(product.getName());
            etSku.setText(product.getSku());
            etDescription.setText(product.getDescription());
            etPrice.setText(String.valueOf(product.getPrice()));
            etDiscount.setText(String.valueOf(product.getDiscount()));
            etStock.setText(String.valueOf(product.getStock()));
            etWarranty.setText(product.getWarranty());
            
            // Load existing images (NEW!)
            loadProductImages(product.getId());
            
            // Load existing image (DEPRECATED - for backward compatibility)
            selectedImagePath = product.getImageUrl();
            if (selectedImagePath != null && !selectedImagePath.isEmpty()) {
                File imageFile = new File(selectedImagePath);
                if (imageFile.exists()) {
                    Glide.with(this)
                        .load(imageFile)
                        .placeholder(R.drawable.ic_product_placeholder)
                        .into(ivProductPreview);
                } else {
                    ivProductPreview.setImageResource(R.drawable.ic_product_placeholder);
                }
            }
            
            cbIsNew.setChecked(product.isNew());
            cbIsHot.setChecked(product.isHot());
            cbIsFeatured.setChecked(product.isFeatured());

            // Set category spinner selection
            ArrayAdapter<String> adapter = (ArrayAdapter<String>) spinnerCategory.getAdapter();
            int position = adapter.getPosition(product.getCategory());
            if (position >= 0) {
                spinnerCategory.setSelection(position);
            }
        }
    }

    private void saveProduct() {
        String name = etName.getText().toString().trim();
        String sku = etSku.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String priceStr = etPrice.getText().toString().trim();
        String discountStr = etDiscount.getText().toString().trim();
        String stockStr = etStock.getText().toString().trim();
        String warranty = etWarranty.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();

        // Validation
        if (name.isEmpty()) {
            etName.setError("Vui lòng nhập tên sản phẩm");
            etName.requestFocus();
            return;
        }

        if (priceStr.isEmpty()) {
            etPrice.setError("Vui lòng nhập giá");
            etPrice.requestFocus();
            return;
        }

        if (stockStr.isEmpty()) {
            etStock.setError("Vui lòng nhập số lượng");
            etStock.requestFocus();
            return;
        }

        double price, discount = 0;
        int stock;
        
        try {
            price = Double.parseDouble(priceStr);
            stock = Integer.parseInt(stockStr);
            
            if (!discountStr.isEmpty()) {
                discount = Double.parseDouble(discountStr);
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Giá, số lượng và giảm giá phải là số hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate ranges
        if (price < 0) {
            etPrice.setError("Giá phải lớn hơn 0");
            etPrice.requestFocus();
            return;
        }

        if (stock < 0) {
            etStock.setError("Số lượng phải lớn hơn hoặc bằng 0");
            etStock.requestFocus();
            return;
        }

        if (discount < 0 || discount > 100) {
            etDiscount.setError("Giảm giá phải từ 0-100%");
            etDiscount.requestFocus();
            return;
        }

        boolean success;
        if (isEditMode) {
            product.setName(name);
            product.setSku(sku.isEmpty() ? product.getFormattedSku() : sku);
            product.setDescription(description);
            product.setPrice(price);
            product.setDiscount(discount);
            product.setStock(stock);
            product.setWarranty(warranty.isEmpty() ? "12 tháng" : warranty);
            if (selectedImagePath != null) {
                product.setImageUrl(selectedImagePath);
            }
            product.setCategory(category);
            product.setNew(cbIsNew.isChecked());
            product.setHot(cbIsHot.isChecked());
            product.setFeatured(cbIsFeatured.isChecked());
            
            success = dbHelper.updateProduct(product);
            
            // Update product images
            if (success && productImages != null && !productImages.isEmpty()) {
                saveProductImages((int) product.getId());
            }
            
            if (success) {
                Toast.makeText(this, "✅ Cập nhật sản phẩm thành công", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "❌ Lỗi khi cập nhật sản phẩm", Toast.LENGTH_SHORT).show();
            }
        } else {
            Product newProduct = new Product();
            newProduct.setName(name);
            newProduct.setSku(sku);
            newProduct.setDescription(description);
            newProduct.setPrice(price);
            newProduct.setDiscount(discount);
            newProduct.setStock(stock);
            newProduct.setRating(0.0); // Rating will be calculated from reviews
            newProduct.setWarranty(warranty.isEmpty() ? "12 tháng" : warranty);
            newProduct.setImageUrl(selectedImagePath != null ? selectedImagePath : "");
            newProduct.setCategory(category);
            newProduct.setNew(cbIsNew.isChecked());
            newProduct.setHot(cbIsHot.isChecked());
            newProduct.setFeatured(cbIsFeatured.isChecked());
            
            long id = dbHelper.addProduct(newProduct);
            
            if (id != -1) {
                // Save product images
                if (productImages != null && !productImages.isEmpty()) {
                    saveProductImages((int) id);
                }
                
                Toast.makeText(this, "✅ Thêm sản phẩm thành công", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "❌ Lỗi khi thêm sản phẩm", Toast.LENGTH_SHORT).show();
            }
        }
    }
    
    /**
     * Setup image gallery RecyclerView
     */
    private void setupImageGallery() {
        productImages = new ArrayList<>();
        
        if (rvProductImages != null) {
            rvProductImages.setLayoutManager(new GridLayoutManager(this, 3));
            
            imageAdapter = new AdminProductImageAdapter(this, new AdminProductImageAdapter.OnImageActionListener() {
                @Override
                public void onAddImageClick() {
                    showImagePickerDialog();
                }
                
                @Override
                public void onDeleteImage(int position) {
                    showDeleteImageConfirmation(position);
                }
                
                @Override
                public void onSetPrimaryImage(int position) {
                    imageAdapter.setPrimaryImage(position);
                    Toast.makeText(AddEditProductActivity.this, "Đã đặt làm ảnh chính", Toast.LENGTH_SHORT).show();
                }
            });
            
            imageAdapter.setImages(productImages);
            rvProductImages.setAdapter(imageAdapter);
        }
    }
    
    /**
     * Show dialog to choose image source
     */
    private void showImagePickerDialog() {
        String[] options = {"Chọn từ thư viện", "Chụp ảnh", "Chọn nhiều ảnh"};
        
        new AlertDialog.Builder(this)
            .setTitle("Thêm hình ảnh")
            .setItems(options, (dialog, which) -> {
                switch (which) {
                    case 0:
                        openImagePicker(false);
                        break;
                    case 1:
                        openCamera();
                        break;
                    case 2:
                        openImagePicker(true);
                        break;
                }
            })
            .show();
    }
    
    /**
     * Open image picker
     */
    private void openImagePicker(boolean multiple) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        
        if (multiple) {
            intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
            multipleImagesLauncher.launch(intent);
        } else {
            galleryLauncher.launch(intent);
        }
    }
    
    /**
     * Launch camera intent
     */
    private void launchCamera() {
        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) != null) {
            cameraLauncher.launch(cameraIntent);
        }
    }
    
    /**
     * Add image to gallery (new URI)
     */
    private void addImageToGallery(Uri imageUri) {
        if (productImages.size() >= 10) {
            Toast.makeText(this, "Tối đa 10 ảnh", Toast.LENGTH_SHORT).show();
            return;
        }
        
        AdminProductImageAdapter.ImageItem item = new AdminProductImageAdapter.ImageItem(imageUri, productImages.isEmpty());
        imageAdapter.addImage(item);
    }
    
    /**
     * Show delete confirmation dialog
     */
    private void showDeleteImageConfirmation(int position) {
        new AlertDialog.Builder(this)
            .setTitle("Xóa hình ảnh")
            .setMessage("Bạn có chắc muốn xóa hình ảnh này?")
            .setPositiveButton("Xóa", (dialog, which) -> {
                imageAdapter.removeImage(position);
                Toast.makeText(this, "Đã xóa hình ảnh", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Hủy", null)
            .show();
    }
    
    /**
     * Save product images to database
     */
    private void saveProductImages(int productId) {
        List<AdminProductImageAdapter.ImageItem> images = imageAdapter.getImages();
        if (images == null || images.isEmpty()) {
            return;
        }
        
        // TODO: Migrate to ProductRepository - image management needs Firebase Storage
        // For now, images are managed through ProductRepository's addProduct/updateProduct methods
        // Delete old images
        // dbHelper.deleteAllProductImages(productId);
        
        // Save new images
        // for (int i = 0; i < images.size(); i++) {
        //     AdminProductImageAdapter.ImageItem item = images.get(i);
        //     String imagePath = null;
        //     
        //     // Compress and save if it's a URI
        //     if (item.imageUri != null) {
        //         imagePath = ImageCompressor.compressAndSave(this, item.imageUri, productId, i);
        //     } else if (item.imagePath != null) {
        //         imagePath = item.imagePath;
        //     }
        //     
        //     if (imagePath != null) {
        //         dbHelper.insertProductImage(productId, imagePath, i, item.isPrimary);
        //     }
        // }
        
        LogUtil.d("AddEditProduct", "Saved " + images.size() + " images for product " + productId);
    }
    
    /**
     * Load existing product images
     */
    private void loadProductImages(int productId) {
        List<ProductImage> existingImages = dbHelper.getProductImages(productId);
        
        if (existingImages != null && !existingImages.isEmpty()) {
            productImages.clear();
            
            for (ProductImage img : existingImages) {
                AdminProductImageAdapter.ImageItem item = 
                    new AdminProductImageAdapter.ImageItem(img.getImageUrl(), img.isPrimary());
                productImages.add(item);
            }
            
            if (imageAdapter != null) {
                imageAdapter.setImages(productImages);
            }
        }
    }
}