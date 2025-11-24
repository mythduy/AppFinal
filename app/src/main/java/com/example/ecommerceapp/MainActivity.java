package com.example.ecommerceapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.example.ecommerceapp.adapters.BannerAdapter;
import com.example.ecommerceapp.adapters.CategoryAdapter;
import com.example.ecommerceapp.adapters.ProductAdapter;
import com.example.ecommerceapp.models.Product;
import com.example.ecommerceapp.models.User;
import com.example.ecommerceapp.repository.ProductRepository;
import com.example.ecommerceapp.repository.CartRepository;
import com.example.ecommerceapp.repository.UserRepository;
import com.example.ecommerceapp.utils.LogUtil;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {
    private MaterialToolbar toolbar;
    private SearchView searchView;
    private android.widget.ImageView ivAppLogo;
    private com.google.android.material.imageview.ShapeableImageView ivProfile;
    private TextView tvCartBadge;
    private ViewPager2 vpBanner;
    private TabLayout tabLayout;
    private RecyclerView rvCategories, rvProducts;
    private BottomNavigationView bottomNav;
    private Handler bannerHandler;
    private Runnable bannerRunnable;
    private ProductAdapter productAdapter;
    private CategoryAdapter categoryAdapter;
    private ProductRepository productRepository;
    private CartRepository cartRepository;
    private UserRepository userRepository;
    private String userId;
    private int cartCount = 0;
    private com.example.ecommerceapp.utils.ProductFilterHelper filterHelper;
    private MaterialButton btnFilter, btnSort;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_main);

            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            userId = prefs.getString("user_id", null);

            // Initialize Firebase Repositories
            productRepository = ProductRepository.getInstance();
            cartRepository = CartRepository.getInstance();
            userRepository = UserRepository.getInstance();
            
            // TODO: Data migration from SQLite to Firestore will be done separately
            // For now, Firebase will start with empty data

            initViews();
            setupToolbar();
            setupBanner();
            setupTabs();
            setupCategories();
            setupProducts();
            setupBottomNavigation();

            loadProducts("all");
        } catch (Exception e) {
            LogUtil.e("MainActivity", "Error initializing MainActivity", e);
            Toast.makeText(this, "Lỗi: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        searchView = findViewById(R.id.searchView);
        ivAppLogo = findViewById(R.id.ivAppLogo);
        ivProfile = findViewById(R.id.ivProfile);
        tvCartBadge = findViewById(R.id.tvCartBadge);
        vpBanner = findViewById(R.id.vpBanner);
        tabLayout = findViewById(R.id.tabLayout);
        rvCategories = findViewById(R.id.rvCategories);
        rvProducts = findViewById(R.id.rvProducts);
        bottomNav = findViewById(R.id.bottomNav);
        btnFilter = findViewById(R.id.btnFilter);
        btnSort = findViewById(R.id.btnSort);
        
        // TODO: Refactor filter helper to use ProductRepository
        // filterHelper = new com.example.ecommerceapp.utils.ProductFilterHelper(
        //     this, productRepository, filteredProducts -> {
        //         productAdapter.updateProducts(filteredProducts);
        //         if (filteredProducts.isEmpty()) {
        //             Toast.makeText(this, "Không tìm thấy sản phẩm phù hợp", Toast.LENGTH_SHORT).show();
        //         }
        //     });
        
        // Setup filter and sort buttons - Temporarily disabled
        btnFilter.setOnClickListener(v -> Toast.makeText(this, "Filter sẽ được cập nhật sau", Toast.LENGTH_SHORT).show());
        btnSort.setOnClickListener(v -> Toast.makeText(this, "Sort sẽ được cập nhật sau", Toast.LENGTH_SHORT).show());
        
        // Setup "Xem tất cả" button
        findViewById(R.id.tvViewAllCategories).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, CategoriesActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
        
        // Setup app logo click - refresh trang
        ivAppLogo.setOnClickListener(v -> {
            refreshPage();
        });
        
        // Setup app logo LONG CLICK - open migration tool (admin only)
        ivAppLogo.setOnLongClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, DataMigrationActivity.class);
            startActivity(intent);
            return true;
        });
        
        // Setup profile avatar click
        ivProfile.setOnClickListener(v -> {
            if (userId == null || userId.isEmpty()) {
                Toast.makeText(this, "Vui lòng đăng nhập 🔐", Toast.LENGTH_SHORT).show();
                Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            } else {
                // Hiển thị menu với giỏ hàng và profile
                showProfileMenu();
            }
        });
        
        // Setup search view
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                searchProducts(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    loadProducts("all");
                } else {
                    searchProducts(newText);
                }
                return true;
            }
        });
    }
    
    private void refreshPage() {
        // Clear search
        searchView.setQuery("", false);
        searchView.clearFocus();
        
        // Reset tab về đầu tiên
        if (tabLayout.getTabCount() > 0) {
            TabLayout.Tab firstTab = tabLayout.getTabAt(0);
            if (firstTab != null) {
                firstTab.select();
            }
        }
        
        // Reload products
        loadProducts("new");
        
        // Scroll to top
        if (rvProducts != null) {
            rvProducts.smoothScrollToPosition(0);
        }
        
        // Show feedback
        Toast.makeText(this, "Đã làm mới 🔄", Toast.LENGTH_SHORT).show();
    }
    
    private void showProfileMenu() {
        // Tạo popup menu khi click vào avatar
        android.widget.PopupMenu popup = new android.widget.PopupMenu(this, ivProfile);
        popup.getMenuInflater().inflate(R.menu.profile_menu, popup.getMenu());
        
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            
            if (id == R.id.action_cart) {
                Intent intent = new Intent(this, CartActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                return true;
            } else if (id == R.id.action_orders) {
                Intent intent = new Intent(this, OrderHistoryActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                return true;
            } else if (id == R.id.action_profile) {
                Intent intent = new Intent(this, ProfileActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                return true;
            }
            
            return false;
        });
        
        popup.show();
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("");
        }
    }

    private void setupBanner() {
        List<Integer> bannerImages = new ArrayList<>();
        bannerImages.add(R.drawable.banner1);
        bannerImages.add(R.drawable.banner2);
        bannerImages.add(R.drawable.banner3);

        BannerAdapter bannerAdapter = new BannerAdapter(bannerImages);
        vpBanner.setAdapter(bannerAdapter);
        
        // Optimize ViewPager2 performance
        vpBanner.setOffscreenPageLimit(1); // Cache 1 page on each side
        vpBanner.setPageTransformer(new ViewPager2.PageTransformer() {
            @Override
            public void transformPage(@androidx.annotation.NonNull android.view.View page, float position) {
                // Simple fade animation - much lighter than scale/translate
                if (position < -1 || position > 1) {
                    page.setAlpha(0f);
                } else {
                    page.setAlpha(1f - Math.abs(position) * 0.3f);
                }
            }
        });

        // Auto scroll banner with Handler (more efficient)
        bannerHandler = new Handler(Looper.getMainLooper());
        bannerRunnable = new Runnable() {
            @Override
            public void run() {
                int currentItem = vpBanner.getCurrentItem();
                int nextItem = (currentItem + 1) % bannerImages.size();
                vpBanner.setCurrentItem(nextItem, true);
                bannerHandler.postDelayed(this, 5000); // 5 seconds delay for better viewing
            }
        };
        bannerHandler.postDelayed(bannerRunnable, 5000);
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("Sản phẩm mới"));
        tabLayout.addTab(tabLayout.newTab().setText("Nổi bật"));
        tabLayout.addTab(tabLayout.newTab().setText("Bán chạy"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        loadProducts("new");
                        break;
                    case 1:
                        loadProducts("featured");
                        break;
                    case 2:
                        loadProducts("bestseller");
                        break;
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupCategories() {
        rvCategories.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(
                this, androidx.recyclerview.widget.LinearLayoutManager.HORIZONTAL, false));

        // Load categories from Firestore
        productRepository.getAllCategories(new ProductRepository.OnCategoriesCallback() {
            @Override
            public void onSuccess(List<String> categories) {
                categoryAdapter = new CategoryAdapter(MainActivity.this, categories, category -> {
                    loadProductsByCategory(category);
                    tabLayout.selectTab(null);
                });
                rvCategories.setAdapter(categoryAdapter);
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(MainActivity.this, "Lỗi tải danh mục: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupProducts() {
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(this, new ArrayList<>(), product -> {
            Intent intent = new Intent(MainActivity.this, ProductDetailActivity.class);
            intent.putExtra("product_id", product.getDocumentId());
            startActivity(intent);
        });
        
        // Đăng ký listener để cập nhật badge giỏ hàng ngay lập tức
        productAdapter.setOnCartUpdateListener(() -> updateCartBadge());
        
        rvProducts.setAdapter(productAdapter);
    }

    private void setupBottomNavigation() {
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            
            // Always update cart badge when any tab is clicked
            updateCartBadge();

            if (id == R.id.nav_home) {
                return true;
            } else if (id == R.id.nav_categories) {
                Intent intent = new Intent(MainActivity.this, CategoriesActivity.class);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                return true;
            } else if (id == R.id.nav_cart) {
                // Kiểm tra đăng nhập khi vào giỏ hàng
                if (userId == null || userId.isEmpty()) {
                    Toast.makeText(this, "Vui lòng đăng nhập để xem giỏ hàng", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    startActivity(intent);
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                } else {
                    Intent intent = new Intent(MainActivity.this, CartActivity.class);
                    startActivity(intent);
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                }
                return true;
            } else if (id == R.id.nav_profile) {
                // Kiểm tra đăng nhập khi vào trang cá nhân
                if (userId == null || userId.isEmpty()) {
                    Toast.makeText(this, "Vui lòng đăng nhập", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                    startActivity(intent);
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                } else {
                    Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                    startActivity(intent);
                    overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                }
                return true;
            }

            return false;
        });

        updateCartBadge();
    }

    private void loadProducts(String type) {
        ProductRepository.OnProductsCallback callback = new ProductRepository.OnProductsCallback() {
            @Override
            public void onSuccess(List<Product> products) {
                productAdapter.updateProducts(products);
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(MainActivity.this, "Lỗi tải sản phẩm: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        
        switch (type) {
            case "new":
                productRepository.getNewProducts(callback);
                break;
            case "featured":
                productRepository.getFeaturedProducts(callback);
                break;
            case "bestseller":
                productRepository.getHotProducts(callback); // Hot = Bestseller
                break;
            default:
                productRepository.getAllProducts(callback);
        }
    }

    private void loadProductsByCategory(String category) {
        productRepository.getProductsByCategory(category, new ProductRepository.OnProductsCallback() {
            @Override
            public void onSuccess(List<Product> products) {
                productAdapter.updateProducts(products);
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(MainActivity.this, "Lỗi tải sản phẩm: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateCartBadge() {
        if (userId != null && !userId.isEmpty()) {
            cartRepository.getCartItemCount(userId, count -> {
                cartCount = count;
                
                // Update badge in bottom navigation
                BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_cart);
                if (cartCount > 0) {
                    badge.setVisible(true);
                    badge.setNumber(cartCount);
                    badge.setBackgroundColor(androidx.core.content.ContextCompat.getColor(MainActivity.this, R.color.colorRed));
                } else {
                    badge.setVisible(false);
                }
                
                // Update badge in toolbar
                if (cartCount > 0) {
                    tvCartBadge.setText(String.valueOf(cartCount));
                    tvCartBadge.setVisibility(View.VISIBLE);
                } else {
                    tvCartBadge.setVisibility(View.GONE);
                }
            });
        } else {
            tvCartBadge.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // No menu needed - using custom toolbar buttons
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // No menu items - using custom toolbar buttons
        return super.onOptionsItemSelected(item);
    }

    private void searchProducts(String query) {
        productRepository.searchProducts(query, new ProductRepository.OnProductsCallback() {
            @Override
            public void onSuccess(List<Product> products) {
                productAdapter.updateProducts(products);
            }
            
            @Override
            public void onFailure(Exception e) {
                Toast.makeText(MainActivity.this, "Lỗi tìm kiếm: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
        tabLayout.selectTab(null);
    }

    private void loadUserAvatar() {
        if (userId != null && !userId.isEmpty()) {
            userRepository.getUserById(userId, new UserRepository.OnUserCallback() {
                @Override
                public void onSuccess(User user) {
                    if (user != null && user.getAvatarUrl() != null && !user.getAvatarUrl().isEmpty()) {
                        // Load from Firebase Storage URL or assets
                        Glide.with(MainActivity.this)
                                .load(user.getAvatarUrl())
                                .circleCrop()
                                .placeholder(R.drawable.ic_avatar_placeholder)
                                .into(ivProfile);
                    } else {
                        ivProfile.setImageResource(R.drawable.ic_avatar_placeholder);
                    }
                }
                
                @Override
                public void onFailure(Exception e) {
                    ivProfile.setImageResource(R.drawable.ic_avatar_placeholder);
                }
            });
        } else {
            ivProfile.setImageResource(R.drawable.ic_avatar_placeholder);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        
        // Cập nhật lại userId khi quay lại (sau khi đăng nhập)
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userId = prefs.getString("user_id", null);
        
        // Load avatar mới nhất
        loadUserAvatar();
        
        updateCartBadge();
        
        // Resume banner auto-scroll
        if (bannerHandler != null && bannerRunnable != null) {
            bannerHandler.postDelayed(bannerRunnable, 5000);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Stop banner auto-scroll to save resources
        if (bannerHandler != null && bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up banner handler
        if (bannerHandler != null && bannerRunnable != null) {
            bannerHandler.removeCallbacks(bannerRunnable);
        }
    }
}