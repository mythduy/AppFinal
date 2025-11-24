package com.example.ecommerceapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.ecommerceapp.adapters.ProductImagePagerAdapter;
import com.example.ecommerceapp.adapters.ProductImageThumbnailAdapter;
import com.example.ecommerceapp.models.Product;
import com.example.ecommerceapp.models.ProductImage;
import com.example.ecommerceapp.models.Review;
import com.example.ecommerceapp.repository.ProductRepository;
import com.example.ecommerceapp.repository.CartRepository;
import com.example.ecommerceapp.repository.WishlistRepository;
import com.example.ecommerceapp.repository.ReviewRepository;
import com.example.ecommerceapp.repository.OrderRepository;
import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.button.MaterialButton;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductDetailActivity extends AppCompatActivity {
    // Image gallery views
    private ViewPager2 viewPagerImages;
    private RecyclerView rvThumbnails;
    private LinearLayout layoutIndicators;
    private TextView tvImageCounter;
    private ProductImagePagerAdapter imagePagerAdapter;
    private ProductImageThumbnailAdapter thumbnailAdapter;
    private List<ProductImage> productImages;
    private Handler autoScrollHandler;
    private Runnable autoScrollRunnable;
    private int currentImagePosition = 0;
    
    private ImageView ivProduct;
    private TextView tvName, tvPrice, tvDescription, tvCategory, tvStock;
    private TextView tvSKU, tvWarranty, tvQuantity, tvTotalPrice, tvRating;
    private TextView tvReviewCount, tvAverageRating, tvRatingCount, tvSold;
    private android.widget.RatingBar ratingBarAverage, ratingBarHeader;
    private MaterialButton btnAddToCart, btnBuyNow, btnFavorite, btnShare;
    private MaterialButton btnIncrement, btnDecrement, btnWriteReview;
    private CollapsingToolbarLayout collapsingToolbar;
    private Toolbar toolbar;
    private androidx.recyclerview.widget.RecyclerView rvReviews, rvRelatedProducts;
    private android.widget.LinearLayout layoutEmptyReviews;
    private TextView tvNoRelatedProducts;
    private com.google.android.material.card.MaterialCardView cardRelatedProducts;
    private com.example.ecommerceapp.adapters.ReviewAdapter reviewAdapter;
    private com.example.ecommerceapp.adapters.ProductAdapter relatedProductsAdapter;
    private ProductRepository productRepository;
    private CartRepository cartRepository;
    private WishlistRepository wishlistRepository;
    private ReviewRepository reviewRepository;
    private OrderRepository orderRepository;
    private Product product;
    private String userId;
    private boolean isAdmin;
    private int quantity = 1;
    private boolean isFavorite = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", null);
        String userRole = prefs.getString("user_role", "customer");
        isAdmin = userRole != null && "admin".equalsIgnoreCase(userRole.trim());
        
        // Debug log
        android.util.Log.d("ProductDetail", "userId = " + userId);
        android.util.Log.d("ProductDetail", "userRole = " + userRole);
        android.util.Log.d("ProductDetail", "isAdmin = " + isAdmin);

        // Initialize Firebase Repositories
        productRepository = ProductRepository.getInstance();
        cartRepository = CartRepository.getInstance();
        wishlistRepository = WishlistRepository.getInstance();
        reviewRepository = ReviewRepository.getInstance();
        orderRepository = OrderRepository.getInstance();

        // Initialize views
        initViews();

        // Setup toolbar
        setupToolbar();

        // Load product data
        String productId = getIntent().getStringExtra("product_id");
        if (productId == null || productId.isEmpty()) {
            Toast.makeText(this, "ID sản phẩm không hợp lệ", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        loadProductDetails(productId);

        // Setup click listeners
        setupClickListeners();

        // Apply animations
        applyAnimations();
    }

    private void initViews() {
        try {
            collapsingToolbar = findViewById(R.id.collapsingToolbar);
            toolbar = findViewById(R.id.toolbar);
            
            // Image gallery views
            viewPagerImages = findViewById(R.id.viewPagerImages);
            rvThumbnails = findViewById(R.id.rvThumbnails);
            layoutIndicators = findViewById(R.id.layoutIndicators);
            tvImageCounter = findViewById(R.id.tvImageCounter);
            ivProduct = findViewById(R.id.ivProduct); // Keep for backward compatibility
            
            tvName = findViewById(R.id.tvName);
            tvPrice = findViewById(R.id.tvPrice);
            tvDescription = findViewById(R.id.tvDescription);
            tvCategory = findViewById(R.id.tvCategory);
            tvStock = findViewById(R.id.tvStock);
            tvSKU = findViewById(R.id.tvSKU);
            tvWarranty = findViewById(R.id.tvWarranty);
            tvRating = findViewById(R.id.tvRating);
            tvQuantity = findViewById(R.id.tvQuantity);
            tvTotalPrice = findViewById(R.id.tvTotalPrice);
            tvRatingCount = findViewById(R.id.tvRatingCount);
            tvSold = findViewById(R.id.tvSold);
            btnAddToCart = findViewById(R.id.btnAddToCart);
            btnBuyNow = findViewById(R.id.btnBuyNow);
            btnFavorite = findViewById(R.id.btnFavorite);
            btnShare = findViewById(R.id.btnShare);
            btnIncrement = findViewById(R.id.btnIncrement);
            btnDecrement = findViewById(R.id.btnDecrement);
            
            // Reviews views
            tvReviewCount = findViewById(R.id.tvReviewCount);
            tvAverageRating = findViewById(R.id.tvAverageRating);
            ratingBarAverage = findViewById(R.id.ratingBarAverage);
            ratingBarHeader = findViewById(R.id.ratingBarHeader);
            rvRelatedProducts = findViewById(R.id.rvRelatedProducts);
            tvNoRelatedProducts = findViewById(R.id.tvNoRelatedProducts);
            cardRelatedProducts = findViewById(R.id.cardRelatedProducts);
            btnWriteReview = findViewById(R.id.btnWriteReview);
            rvReviews = findViewById(R.id.rvReviews);
            layoutEmptyReviews = findViewById(R.id.layoutEmptyReviews);
            
            // Setup reviews RecyclerView with error handling
            if (rvReviews != null) {
                rvReviews.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
                int userIdInt = -1;
                try {
                    if (userId != null && !userId.isEmpty()) {
                        userIdInt = Integer.parseInt(userId);
                    }
                } catch (NumberFormatException e) {
                    android.util.Log.e("ProductDetail", "Invalid userId format: " + userId, e);
                }
                reviewAdapter = new com.example.ecommerceapp.adapters.ReviewAdapter(this, userIdInt, isAdmin);
                reviewAdapter.setOnReplyClickListener(this::showSellerReplyDialog);
                rvReviews.setAdapter(reviewAdapter);
            }
        } catch (Exception e) {
            android.util.Log.e("ProductDetail", "Error initializing views", e);
            Toast.makeText(this, "Lỗi khởi tạo giao diện: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        toolbar.setNavigationOnClickListener(v -> {
            onBackPressed();
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });
    }

    private void setupClickListeners() {
        btnAddToCart.setOnClickListener(v -> addToCart());
        btnBuyNow.setOnClickListener(v -> buyNow());
        
        btnFavorite.setOnClickListener(v -> toggleFavorite());
        
        btnShare.setOnClickListener(v -> shareProduct());

        btnIncrement.setOnClickListener(v -> incrementQuantity());
        
        btnDecrement.setOnClickListener(v -> decrementQuantity());
        
        btnWriteReview.setOnClickListener(v -> showWriteReviewDialog());
    }

    private void applyAnimations() {
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in_scale);
        findViewById(R.id.tvName).startAnimation(fadeIn);
    }

    private void loadProductDetails(String productId) {
        // Load product from Firebase
        productRepository.getProductById(productId, new ProductRepository.OnProductCallback() {
            @Override
            public void onSuccess(Product loadedProduct) {
                try {
                    product = loadedProduct;
                    
                    if (product == null) {
                        Toast.makeText(ProductDetailActivity.this, "Không tìm thấy sản phẩm", Toast.LENGTH_SHORT).show();
                        finish();
                        return;
                    }
                    
                    // Set collapsing toolbar title
                    if (collapsingToolbar != null) {
                        collapsingToolbar.setTitle(product.getName());
                    }

                    // Product basic info
                    if (tvName != null) {
                        tvName.setText(product.getName());
                    }
                } catch (Exception e) {
                    android.util.Log.e("ProductDetail", "Error in onSuccess", e);
                    Toast.makeText(ProductDetailActivity.this, "Lỗi hiển thị sản phẩm: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                
                // Display price with discount if available
                if (tvPrice != null) {
                    if (product.getDiscount() > 0) {
                        tvPrice.setText(formatPrice(product.getFinalPrice()) + " (Giảm " + 
                                      String.format("%.0f", product.getDiscount()) + "%)");
                    } else {
                        tvPrice.setText(formatPrice(product.getPrice()));
                    }
                }
                
                if (tvDescription != null) {
                    tvDescription.setText(product.getDescription());
                }
                
                // Product details
                if (tvCategory != null) {
                    tvCategory.setText(product.getCategory());
                }
                
                // Handle stock display and button states
                if (product.getStock() <= 0) {
                    if (tvStock != null) {
                        tvStock.setText("Hết hàng");
                        tvStock.setTextColor(getResources().getColor(R.color.colorRed));
                    }
                    
                    // Disable buttons when out of stock
                    if (btnAddToCart != null) {
                        btnAddToCart.setEnabled(false);
                        btnAddToCart.setAlpha(0.5f);
                        btnAddToCart.setText("Hết hàng");
                    }
                    
                    if (btnBuyNow != null) {
                        btnBuyNow.setEnabled(false);
                        btnBuyNow.setAlpha(0.5f);
                        btnBuyNow.setText("Hết hàng");
                    }
                    
                    if (btnIncrement != null) btnIncrement.setEnabled(false);
                    if (btnDecrement != null) btnDecrement.setEnabled(false);
                } else {
                    if (tvStock != null) {
                        tvStock.setText("Còn " + product.getStock() + " sp");
                        tvStock.setTextColor(getResources().getColor(R.color.colorGreen));
                    }
                    
                    // Enable buttons when in stock
                    if (btnAddToCart != null) {
                        btnAddToCart.setEnabled(true);
                        btnAddToCart.setAlpha(1.0f);
                        btnAddToCart.setText("Thêm vào giỏ");
                    }
                    
                    if (btnBuyNow != null) {
                        btnBuyNow.setEnabled(true);
                        btnBuyNow.setAlpha(1.0f);
                        btnBuyNow.setText("Mua ngay");
                    }
                    
                    if (btnIncrement != null) btnIncrement.setEnabled(true);
                    if (btnDecrement != null) btnDecrement.setEnabled(true);
                }
                
                if (tvSKU != null) {
                    tvSKU.setText(product.getFormattedSku());
                }
                if (tvWarranty != null) {
                    tvWarranty.setText(product.getWarranty());
                }
                
                // Update rating display in header
                double rating = product.getRating();
                reviewRepository.getReviewCount(String.valueOf(product.getId()), count -> {
                    if (rating > 0 && count > 0) {
                        tvRating.setText(String.format("%.1f", rating));
                        tvRatingCount.setText("(" + count + " đánh giá)");
                        ratingBarHeader.setRating((float) rating);
                    } else {
                        tvRating.setText("0.0");
                        tvRatingCount.setText("(Chưa có đánh giá)");
                        ratingBarHeader.setRating(0);
                    }
                });
                
                // Update sold count
                orderRepository.getProductSoldCount(String.valueOf(product.getId()), count -> {
                    tvSold.setText("Đã bán: " + count);
                });
            
                // Initial quantity and total
                updateQuantityAndTotal();

                // Load product images (NEW!)
                loadProductImages(product.getId());

                // Load product image - support both file path and URL (DEPRECATED - kept for backward compatibility)
                if (ivProduct != null && (productImages == null || productImages.isEmpty())) {
                    if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
                        java.io.File imageFile = new java.io.File(product.getImageUrl());
                        if (imageFile.exists()) {
                            // Load from internal storage
                            Glide.with(ProductDetailActivity.this)
                                .load(imageFile)
                                .placeholder(R.drawable.ic_product_placeholder)
                                .error(R.drawable.ic_product_placeholder)
                                .centerCrop()
                                .into(ivProduct);
                        } else if (product.getImageUrl().startsWith("http://") || 
                                  product.getImageUrl().startsWith("https://")) {
                            // Try loading as URL if it's a valid URL
                            Glide.with(ProductDetailActivity.this)
                                .load(product.getImageUrl())
                                .placeholder(R.drawable.ic_product_placeholder)
                                .error(R.drawable.ic_product_placeholder)
                                .diskCacheStrategy(DiskCacheStrategy.ALL)
                                .centerCrop()
                                .into(ivProduct);
                        } else {
                            // Invalid path - use placeholder
                            ivProduct.setImageResource(R.drawable.ic_product_placeholder);
                        }
                    } else {
                        ivProduct.setImageResource(R.drawable.ic_product_placeholder);
                    }
                }

                // Check if product is in wishlist
                checkFavoriteStatus();
                
                // Load reviews
                loadReviews();
                
                // Load related products
                loadRelatedProducts();
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(ProductDetailActivity.this, "Không thể tải sản phẩm: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void incrementQuantity() {
        if (product != null && quantity < product.getStock()) {
            quantity++;
            updateQuantityAndTotal();
            
            // Animation feedback
            Animation scale = AnimationUtils.loadAnimation(this, R.anim.fade_in_scale);
            tvQuantity.startAnimation(scale);
        } else {
            Toast.makeText(this, "⚠️ Đã đạt số lượng tối đa trong kho", Toast.LENGTH_SHORT).show();
        }
    }

    private void decrementQuantity() {
        if (quantity > 1) {
            quantity--;
            updateQuantityAndTotal();
            
            // Animation feedback
            Animation scale = AnimationUtils.loadAnimation(this, R.anim.fade_in_scale);
            tvQuantity.startAnimation(scale);
        } else {
            Toast.makeText(this, "⚠️ Số lượng tối thiểu là 1", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateQuantityAndTotal() {
        tvQuantity.setText(String.valueOf(quantity));
        if (product != null) {
            double totalPrice = product.getFinalPrice() * quantity;
            tvTotalPrice.setText(formatPrice(totalPrice));
        }
    }

    private void toggleFavorite() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để sử dụng tính năng yêu thích", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }

        isFavorite = !isFavorite;
        
        if (isFavorite) {
            // Add to wishlist
            wishlistRepository.addToWishlist(userId, product.getId(), new WishlistRepository.OnWishlistCallback() {
                @Override
                public void onSuccess() {
                    btnFavorite.setIcon(getDrawable(R.drawable.ic_favorite_filled));
                    Toast.makeText(ProductDetailActivity.this, "❤️ Đã thêm vào yêu thích", Toast.LENGTH_SHORT).show();
                }
                
                @Override
                public void onFailure(Exception e) {
                    isFavorite = false;
                    Toast.makeText(ProductDetailActivity.this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            // Remove from wishlist
            wishlistRepository.removeFromWishlist(userId, product.getId(), new WishlistRepository.OnWishlistCallback() {
                @Override
                public void onSuccess() {
                    btnFavorite.setIcon(getDrawable(R.drawable.ic_favorite_border));
                    Toast.makeText(ProductDetailActivity.this, "💔 Đã xóa khỏi yêu thích", Toast.LENGTH_SHORT).show();
                }
                
                @Override
                public void onFailure(Exception e) {
                    isFavorite = true;
                    Toast.makeText(ProductDetailActivity.this, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }

        // Animation
        Animation scale = AnimationUtils.loadAnimation(this, R.anim.fade_in_scale);
        btnFavorite.startAnimation(scale);
    }

    private void checkFavoriteStatus() {
        if (userId != null && !userId.isEmpty() && product != null) {
            wishlistRepository.isInWishlist(userId, product.getId(), isInWishlist -> {
                isFavorite = isInWishlist;
                if (isFavorite) {
                    btnFavorite.setIcon(getDrawable(R.drawable.ic_favorite_filled));
                }
            });
        }
    }

    private void shareProduct() {
        if (product != null) {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            
            String priceText = product.getDiscount() > 0 ? 
                formatPrice(product.getFinalPrice()) + " (Giảm " + String.format("%.0f", product.getDiscount()) + "%)" :
                formatPrice(product.getPrice());
            
            String shareMessage = "Xem sản phẩm tuyệt vời này: " + product.getName() + 
                                "\nGiá: " + priceText +
                                "\n\nTải app Electronics Shop để mua ngay!";
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, product.getName());
            shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
            startActivity(Intent.createChooser(shareIntent, "Chia sẻ qua"));
        }
    }

    private void addToCart() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để thêm vào giỏ hàng", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        
        if (product.getStock() > 0) {
            // Show loading
            btnAddToCart.setEnabled(false);
            btnAddToCart.setText("Đang thêm...");

            cartRepository.addToCart(userId, product.getId(), quantity, new CartRepository.OnCartCallback() {
                @Override
                public void onSuccess() {
                    Toast.makeText(ProductDetailActivity.this, "✅ Đã thêm " + quantity + " sản phẩm vào giỏ hàng", Toast.LENGTH_SHORT).show();
                    
                    // Animation
                    Animation scale = AnimationUtils.loadAnimation(ProductDetailActivity.this, R.anim.fade_in_scale);
                    btnAddToCart.startAnimation(scale);
                    
                    // Reset quantity
                    quantity = 1;
                    updateQuantityAndTotal();
                    
                    // Restore button
                    btnAddToCart.setEnabled(true);
                    btnAddToCart.setText("Thêm vào giỏ");
                }
                
                @Override
                public void onFailure(Exception e) {
                    Toast.makeText(ProductDetailActivity.this, "❌ Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    
                    // Restore button
                    btnAddToCart.setEnabled(true);
                    btnAddToCart.setText("Thêm vào giỏ");
                }
            });
        } else {
            Toast.makeText(this, "❌ Sản phẩm đã hết hàng", Toast.LENGTH_SHORT).show();
        }
    }

    private void buyNow() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để mua hàng", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        
        if (product.getStock() > 0) {
            // Show loading
            btnBuyNow.setEnabled(false);
            btnBuyNow.setText("Đang xử lý...");
            
            // Add to cart first
            cartRepository.addToCart(userId, product.getId(), quantity, new CartRepository.OnCartCallback() {
                @Override
                public void onSuccess() {
                    // Navigate directly to checkout - NOTE: Firebase cart uses String IDs, CheckoutActivity needs migration
                    Toast.makeText(ProductDetailActivity.this, "✅ Đã thêm vào giỏ hàng", Toast.LENGTH_SHORT).show();
                    
                    // For now, just navigate to cart
                    Intent intent = new Intent(ProductDetailActivity.this, CartActivity.class);
                    startActivity(intent);
                    overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
                    
                    // Reset quantity for next purchase
                    quantity = 1;
                    updateQuantityAndTotal();
                    
                    // Restore button
                    btnBuyNow.setEnabled(true);
                    btnBuyNow.setText("Mua ngay");
                }
                
                @Override
                public void onFailure(Exception e) {
                    Toast.makeText(ProductDetailActivity.this, "❌ Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    
                    // Restore button
                    btnBuyNow.setEnabled(true);
                    btnBuyNow.setText("Mua ngay");
                }
            });
        } else {
            Toast.makeText(this, "❌ Sản phẩm đã hết hàng", Toast.LENGTH_SHORT).show();
        }
    }

    private String formatPrice(double price) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        return formatter.format(price);
    }

    private void loadReviews() {
        if (product == null) return;
        
        reviewRepository.getProductReviews(product.getId(), new ReviewRepository.OnReviewsCallback() {
            @Override
            public void onSuccess(java.util.List<com.example.ecommerceapp.models.Review> reviews) {
                // Update review count
                int reviewCount = reviews.size();
                if (reviewCount > 0) {
                    tvReviewCount.setText("(" + reviewCount + " đánh giá)");
                } else {
                    tvReviewCount.setText("(Chưa có đánh giá)");
                }
                
                // Update average rating
                double avgRating = product.getRating();
                if (avgRating > 0) {
                    tvAverageRating.setText(String.format("%.1f", avgRating));
                    ratingBarAverage.setRating((float) avgRating);
                } else {
                    tvAverageRating.setText("0.0");
                    ratingBarAverage.setRating(0);
                }
                
                // Show/hide reviews list
                if (reviews.isEmpty()) {
                    rvReviews.setVisibility(View.GONE);
                    layoutEmptyReviews.setVisibility(View.VISIBLE);
                } else {
                    rvReviews.setVisibility(View.VISIBLE);
                    layoutEmptyReviews.setVisibility(View.GONE);
                    reviewAdapter.updateReviews(reviews);
                }
            }
            
            @Override
            public void onFailure(Exception e) {
                // Show empty state
                rvReviews.setVisibility(View.GONE);
                layoutEmptyReviews.setVisibility(View.VISIBLE);
                tvReviewCount.setText("(Chưa có đánh giá)");
            }
        });
    }

    private void loadRelatedProducts() {
        if (product == null || product.getCategory() == null || product.getCategory().isEmpty()) {
            cardRelatedProducts.setVisibility(View.GONE);
            return;
        }
        
        // Get products by category from Firebase
        productRepository.getProductsByCategory(product.getCategory(), new ProductRepository.OnProductsCallback() {
            @Override
            public void onSuccess(java.util.List<Product> allProducts) {
                java.util.List<Product> relatedProducts = new java.util.ArrayList<>();
                
                for (Product p : allProducts) {
                    // Compare using productId (documentId)
                    if (!p.getProductId().equals(product.getProductId())) {
                        relatedProducts.add(p);
                    }
                }
                
                if (relatedProducts.isEmpty()) {
                    cardRelatedProducts.setVisibility(View.GONE);
                    return;
                }
                
                // Limit to 6 products
                if (relatedProducts.size() > 6) {
                    relatedProducts = relatedProducts.subList(0, 6);
                }
                
                cardRelatedProducts.setVisibility(View.VISIBLE);
                tvNoRelatedProducts.setVisibility(View.GONE);
                
                // Setup horizontal RecyclerView
                androidx.recyclerview.widget.LinearLayoutManager layoutManager = 
                    new androidx.recyclerview.widget.LinearLayoutManager(ProductDetailActivity.this, 
                        androidx.recyclerview.widget.LinearLayoutManager.HORIZONTAL, false);
                rvRelatedProducts.setLayoutManager(layoutManager);
                
                relatedProductsAdapter = new com.example.ecommerceapp.adapters.ProductAdapter(
                    ProductDetailActivity.this, relatedProducts, product1 -> {
                        // Click listener for related product
                        Intent intent = new Intent(ProductDetailActivity.this, ProductDetailActivity.class);
                        intent.putExtra("product_id", product1.getProductId());
                        startActivity(intent);
                        finish(); // Finish current activity to reload with new product
                    });
                rvRelatedProducts.setAdapter(relatedProductsAdapter);
            }
            
            @Override
            public void onFailure(Exception e) {
                cardRelatedProducts.setVisibility(View.GONE);
            }
        });
    }

    private void showWriteReviewDialog() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(this, "Vui lòng đăng nhập để đánh giá sản phẩm", Toast.LENGTH_SHORT).show();
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        
        // Check if user already reviewed this product
        reviewRepository.hasUserReviewedProduct(userId, product.getId(), hasReviewed -> {
            if (hasReviewed) {
                Toast.makeText(ProductDetailActivity.this, "Bạn đã đánh giá sản phẩm này rồi", Toast.LENGTH_SHORT).show();
                return;
            }
                
            // Check if user has purchased this product
            orderRepository.hasUserPurchasedProduct(String.valueOf(product.getId()), new OrderRepository.OnCheckCallback() {
                @Override
                public void onResult(boolean hasPurchased) {
                        if (!hasPurchased) {
                            new androidx.appcompat.app.AlertDialog.Builder(ProductDetailActivity.this)
                                .setTitle("Thông báo")
                                .setMessage("Bạn cần mua và nhận sản phẩm này trước khi có thể đánh giá")
                                .setPositiveButton("OK", null)
                                .show();
                            return;
                        }
                        
                        // User can write review - show dialog
                        showReviewDialogUI();
                    }
                    
                @Override
                public void onFailure(String error) {
                    Toast.makeText(ProductDetailActivity.this, "Lỗi kiểm tra: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
    
    private void showReviewDialogUI() {
        android.app.Dialog dialog = new android.app.Dialog(this);
        dialog.setContentView(R.layout.dialog_write_review);
        dialog.getWindow().setLayout(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        );
        dialog.getWindow().setBackgroundDrawable(
            new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT)
        );
        
        android.widget.RatingBar ratingBar = dialog.findViewById(R.id.ratingBar);
        TextView tvRatingText = dialog.findViewById(R.id.tvRatingText);
        android.widget.EditText etComment = dialog.findViewById(R.id.etComment);
        MaterialButton btnCancel = dialog.findViewById(R.id.btnCancel);
        MaterialButton btnSubmit = dialog.findViewById(R.id.btnSubmit);
        
        // Update rating text when rating changes
        ratingBar.setOnRatingBarChangeListener((bar, rating, fromUser) -> {
            if (rating == 0) {
                tvRatingText.setText("");
            } else if (rating == 1) {
                tvRatingText.setText("Rất tệ");
            } else if (rating == 2) {
                tvRatingText.setText("Tệ");
            } else if (rating == 3) {
                tvRatingText.setText("Bình thường");
            } else if (rating == 4) {
                tvRatingText.setText("Tốt");
            } else if (rating == 5) {
                tvRatingText.setText("Tuyệt vời");
            }
        });
        
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        btnSubmit.setOnClickListener(v -> {
            float rating = ratingBar.getRating();
            String comment = etComment.getText().toString().trim();
            
            if (rating == 0) {
                Toast.makeText(this, "Vui lòng chọn số sao đánh giá", Toast.LENGTH_SHORT).show();
                return;
            }
            
            if (comment.isEmpty()) {
                Toast.makeText(this, "Vui lòng nhập nhận xét", Toast.LENGTH_SHORT).show();
                return;
            }
            
            reviewRepository.addReview(product.getId(), userId, rating, comment, new ReviewRepository.OnReviewCallback() {
                @Override
                public void onSuccess(Review review) {
                    Toast.makeText(ProductDetailActivity.this, "✅ Cảm ơn bạn đã đánh giá", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    
                    // Reload product để lấy rating mới
                    productRepository.getProductById(product.getDocumentId(), new ProductRepository.OnProductCallback() {
                        @Override
                        public void onSuccess(Product updatedProduct) {
                            product = updatedProduct;
                            
                            // Update rating display in header
                            reviewRepository.getReviewCount(String.valueOf(product.getId()), count -> {
                                tvRating.setText(String.format("%.1f", product.getRating()));
                                tvRatingCount.setText("(" + count + " đánh giá)");
                                ratingBarHeader.setRating((float) product.getRating());
                                
                                // Update rating display in review section
                                tvAverageRating.setText(String.format("%.1f", product.getRating()));
                                ratingBarAverage.setRating((float) product.getRating());
                            });
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            // Ignore reload error, just reload reviews
                        }
                    });
                    
                    // Reload reviews list
                    loadReviews();
                }
                
                @Override
                public void onFailure(Exception e) {
                    Toast.makeText(ProductDetailActivity.this, "❌ Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
        
        dialog.show();
    }

    private void showSellerReplyDialog(com.example.ecommerceapp.models.Review review) {
        // Check if user is admin
        if (!isAdmin) {
            Toast.makeText(this, "⚠️ Chỉ admin mới có thể phản hồi đánh giá", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Create dialog
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_seller_reply, null);
        builder.setView(dialogView);
        
        TextView tvReviewUserName = dialogView.findViewById(R.id.tvReviewUserName);
        TextView tvReviewRating = dialogView.findViewById(R.id.tvReviewRating);
        TextView tvReviewComment = dialogView.findViewById(R.id.tvReviewComment);
        com.google.android.material.textfield.TextInputEditText etReply = dialogView.findViewById(R.id.etReply);
        com.google.android.material.textfield.TextInputLayout tilReply = dialogView.findViewById(R.id.tilReply);
        MaterialButton btnCancel = dialogView.findViewById(R.id.btnCancel);
        MaterialButton btnSubmit = dialogView.findViewById(R.id.btnSubmit);
        
        // Fill review info
        tvReviewUserName.setText(review.getUserName());
        tvReviewRating.setText("⭐ " + String.format("%.1f", review.getRating()));
        tvReviewComment.setText(review.getComment());
        
        // Pre-fill existing reply if any
        if (review.hasSellerReply()) {
            etReply.setText(review.getSellerReply());
            btnSubmit.setText("Cập nhật phản hồi");
        }
        
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        
        btnSubmit.setOnClickListener(v -> {
            String reply = etReply.getText().toString().trim();
            
            if (reply.isEmpty()) {
                if (tilReply != null) {
                    tilReply.setError("Vui lòng nhập nội dung phản hồi");
                }
                etReply.requestFocus();
                return;
            }
            
            if (reply.length() < 10) {
                if (tilReply != null) {
                    tilReply.setError("Phản hồi phải có ít nhất 10 ký tự");
                }
                return;
            }
            
            // Clear error
            if (tilReply != null) {
                tilReply.setError(null);
            }
            
            // Disable button to prevent double submit
            btnSubmit.setEnabled(false);
            btnSubmit.setText("Đang gửi...");
            
            // Save reply to Firebase
            reviewRepository.addSellerReply(String.valueOf(review.getId()), reply).addOnSuccessListener(aVoid -> {
                    Toast.makeText(ProductDetailActivity.this, "✅ Đã gửi phản hồi thành công", Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    
                // Reload reviews list
                loadReviews();
            }).addOnFailureListener(e -> {
                Toast.makeText(ProductDetailActivity.this, "❌ Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                btnSubmit.setEnabled(true);
                btnSubmit.setText(review.hasSellerReply() ? "Cập nhật phản hồi" : "Gửi phản hồi");
            });
        });
        
        dialog.show();
    }
    
    /**
     * Load and setup product images gallery
     */
    private void loadProductImages(int productId) {
        // Load images from Firebase
        productRepository.getProductImages(String.valueOf(productId), new ProductRepository.OnImagesCallback() {
            @Override
            public void onSuccess(java.util.List<ProductImage> images) {
                productImages = images;
                
                if (productImages == null || productImages.isEmpty()) {
                    // No images found, hide gallery components
                    if (viewPagerImages != null) viewPagerImages.setVisibility(View.GONE);
                    if (rvThumbnails != null) rvThumbnails.setVisibility(View.GONE);
                    if (layoutIndicators != null) layoutIndicators.setVisibility(View.GONE);
                    if (tvImageCounter != null) tvImageCounter.setVisibility(View.GONE);
                    return;
                }
        
                // Show ViewPager2
                if (viewPagerImages != null) {
                    viewPagerImages.setVisibility(View.VISIBLE);
                    
                    // Setup adapter
                    imagePagerAdapter = new ProductImagePagerAdapter(ProductDetailActivity.this);
            imagePagerAdapter.setImages(productImages);
            viewPagerImages.setAdapter(imagePagerAdapter);
            
            // Page change callback
            viewPagerImages.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    currentImagePosition = position;
                    updateImageCounter(position);
                    updateIndicators(position);
                    if (thumbnailAdapter != null) {
                        thumbnailAdapter.setSelectedPosition(position);
                        rvThumbnails.smoothScrollToPosition(position);
                    }
                    resetAutoScroll();
                }
            });
        }
        
                // Setup thumbnail gallery
                if (rvThumbnails != null && productImages.size() > 1) {
                    rvThumbnails.setVisibility(View.VISIBLE);
                    rvThumbnails.setLayoutManager(new LinearLayoutManager(ProductDetailActivity.this, LinearLayoutManager.HORIZONTAL, false));
                    
                    thumbnailAdapter = new ProductImageThumbnailAdapter(ProductDetailActivity.this);
            thumbnailAdapter.setImages(productImages);
            thumbnailAdapter.setOnThumbnailClickListener(position -> {
                if (viewPagerImages != null) {
                    viewPagerImages.setCurrentItem(position, true);
                }
            });
            rvThumbnails.setAdapter(thumbnailAdapter);
        }
        
        // Setup indicators
        if (layoutIndicators != null && productImages.size() > 1 && productImages.size() <= 5) {
            layoutIndicators.setVisibility(View.VISIBLE);
            setupIndicators();
        }
        
        // Setup counter
        if (tvImageCounter != null && productImages.size() > 1) {
            tvImageCounter.setVisibility(View.VISIBLE);
            updateImageCounter(0);
        }
        
                // Start auto scroll if multiple images
                if (productImages.size() > 1) {
                    startAutoScroll();
                }
            }
            
            @Override
            public void onFailure(String error) {
                // Hide gallery components on error
                if (viewPagerImages != null) viewPagerImages.setVisibility(View.GONE);
                if (rvThumbnails != null) rvThumbnails.setVisibility(View.GONE);
                if (layoutIndicators != null) layoutIndicators.setVisibility(View.GONE);
                if (tvImageCounter != null) tvImageCounter.setVisibility(View.GONE);
            }
        });
    }
    
    /**
     * Setup indicator dots
     */
    private void setupIndicators() {
        if (layoutIndicators == null || productImages == null) return;
        
        layoutIndicators.removeAllViews();
        
        int indicatorSize = (int) (8 * getResources().getDisplayMetrics().density);
        int indicatorMargin = (int) (4 * getResources().getDisplayMetrics().density);
        
        for (int i = 0; i < productImages.size(); i++) {
            View indicator = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(indicatorSize, indicatorSize);
            params.setMargins(indicatorMargin, 0, indicatorMargin, 0);
            indicator.setLayoutParams(params);
            indicator.setBackground(getDrawable(R.drawable.indicator_inactive));
            layoutIndicators.addView(indicator);
        }
        
        updateIndicators(0);
    }
    
    /**
     * Update indicator active state
     */
    private void updateIndicators(int position) {
        if (layoutIndicators == null) return;
        
        for (int i = 0; i < layoutIndicators.getChildCount(); i++) {
            View indicator = layoutIndicators.getChildAt(i);
            indicator.setBackground(getDrawable(
                i == position ? R.drawable.indicator_active : R.drawable.indicator_inactive
            ));
        }
    }
    
    /**
     * Update image counter text
     */
    private void updateImageCounter(int position) {
        if (tvImageCounter != null && productImages != null) {
            tvImageCounter.setText((position + 1) + "/" + productImages.size());
        }
    }
    
    /**
     * Start auto scroll for images
     */
    private void startAutoScroll() {
        if (autoScrollHandler == null) {
            autoScrollHandler = new Handler();
        }
        
        if (autoScrollRunnable == null) {
            autoScrollRunnable = new Runnable() {
                @Override
                public void run() {
                    if (viewPagerImages != null && productImages != null && productImages.size() > 1) {
                        int nextPosition = (currentImagePosition + 1) % productImages.size();
                        viewPagerImages.setCurrentItem(nextPosition, true);
                        autoScrollHandler.postDelayed(this, 4000); // 4 seconds
                    }
                }
            };
        }
        
        autoScrollHandler.postDelayed(autoScrollRunnable, 4000);
    }
    
    /**
     * Reset auto scroll timer
     */
    private void resetAutoScroll() {
        if (autoScrollHandler != null && autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
            autoScrollHandler.postDelayed(autoScrollRunnable, 4000);
        }
    }
    
    /**
     * Stop auto scroll
     */
    private void stopAutoScroll() {
        if (autoScrollHandler != null && autoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(autoScrollRunnable);
        }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        stopAutoScroll();
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        if (productImages != null && productImages.size() > 1) {
            startAutoScroll();
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopAutoScroll();
    }
}