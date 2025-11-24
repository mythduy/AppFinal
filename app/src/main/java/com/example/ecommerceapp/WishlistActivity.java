package com.example.ecommerceapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ecommerceapp.adapters.WishlistAdapter;
import com.example.ecommerceapp.models.Product;
import com.example.ecommerceapp.repository.ProductRepository;
import com.example.ecommerceapp.repository.WishlistRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.List;

public class WishlistActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private RecyclerView rvWishlist;
    private LinearLayout tvEmpty;
    private WishlistAdapter wishlistAdapter;
    private WishlistRepository wishlistRepository;
    private String userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wishlist);

        // Get Firebase user ID
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            userId = currentUser.getUid();
        } else {
            Toast.makeText(this, "Vui lòng đăng nhập", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        wishlistRepository = WishlistRepository.getInstance();

        initViews();
        setupToolbar();
        setupRecyclerView();
        loadWishlist();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        rvWishlist = findViewById(R.id.rvWishlist);
        tvEmpty = findViewById(R.id.tvEmpty);
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Yêu thích");
        }
    }

    private void setupRecyclerView() {
        rvWishlist.setLayoutManager(new GridLayoutManager(this, 2));
        wishlistAdapter = new WishlistAdapter(this, product -> {
            Intent intent = new Intent(WishlistActivity.this, ProductDetailActivity.class);
            intent.putExtra("product_id", product.getId());
            startActivity(intent);
        }, () -> {
            // Callback khi xóa item
            loadWishlist();
        });
        rvWishlist.setAdapter(wishlistAdapter);
    }

    private void loadWishlist() {
        wishlistRepository.getWishlistProducts(userId, new ProductRepository.OnProductsCallback() {
            @Override
            public void onSuccess(List<Product> products) {
                wishlistAdapter.updateProducts(products);

                if (products.isEmpty()) {
                    tvEmpty.setVisibility(View.VISIBLE);
                    rvWishlist.setVisibility(View.GONE);
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setSubtitle("0 sản phẩm");
                    }
                } else {
                    tvEmpty.setVisibility(View.GONE);
                    rvWishlist.setVisibility(View.VISIBLE);
                    if (getSupportActionBar() != null) {
                        getSupportActionBar().setSubtitle(products.size() + " sản phẩm");
                    }
                }
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(WishlistActivity.this, 
                    "Lỗi tải danh sách yêu thích: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
                tvEmpty.setVisibility(View.VISIBLE);
                rvWishlist.setVisibility(View.GONE);
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWishlist();
    }
}
