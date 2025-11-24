package com.example.ecommerceapp.adapters;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.ecommerceapp.LoginActivity;
import com.example.ecommerceapp.R;
import com.example.ecommerceapp.models.Product;
import com.example.ecommerceapp.repository.CartRepository;
import com.example.ecommerceapp.repository.WishlistRepository;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {
    private Context context;
    private List<Product> products;
    private OnProductClickListener listener;
    private CartRepository cartRepository;
    private WishlistRepository wishlistRepository;
    private OnCartUpdateListener cartUpdateListener;

    public interface OnProductClickListener {
        void onProductClick(Product product);
    }

    public interface OnCartUpdateListener {
        void onCartUpdated();
    }

    public ProductAdapter(Context context, List<Product> products, OnProductClickListener listener) {
        this.context = context;
        this.products = products;
        this.listener = listener;
        this.cartRepository = CartRepository.getInstance();
        this.wishlistRepository = WishlistRepository.getInstance();
    }

    public void setOnCartUpdateListener(OnCartUpdateListener listener) {
        this.cartUpdateListener = listener;
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = products.get(position);
        holder.bind(product);
    }

    @Override
    public int getItemCount() {
        return products.size();
    }

    public void updateProducts(List<Product> newProducts) {
        this.products = newProducts;
        notifyDataSetChanged();
    }

    class ProductViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        ImageView ivProduct, ivFavorite;
        TextView tvName, tvPrice, tvStock, tvBadge, tvOutOfStock;
        View btnAddToCart;

        ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (CardView) itemView;
            ivProduct = itemView.findViewById(R.id.ivProduct);
            ivFavorite = itemView.findViewById(R.id.ivFavorite);
            tvName = itemView.findViewById(R.id.tvName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvStock = itemView.findViewById(R.id.tvStock);
            tvBadge = itemView.findViewById(R.id.tvBadge);
            tvOutOfStock = itemView.findViewById(R.id.tvOutOfStock);
            btnAddToCart = itemView.findViewById(R.id.btnAddToCart);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onProductClick(products.get(position));
                }
            });

            ivFavorite.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    toggleWishlist(products.get(position));
                }
            });

            btnAddToCart.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    addToCart(products.get(position));
                }
            });
        }

        void bind(Product product) {
            tvName.setText(product.getName());
            
            // Show discounted price if available
            if (product.getDiscount() > 0) {
                double finalPrice = product.getFinalPrice();
                tvPrice.setText(formatPrice(finalPrice));
            } else {
                tvPrice.setText(formatPrice(product.getPrice()));
            }

            // Handle out of stock display
            boolean isOutOfStock = product.getStock() <= 0;
            
            if (isOutOfStock) {
                // Show out of stock badge
                tvOutOfStock.setVisibility(View.VISIBLE);
                tvStock.setText("Hết hàng");
                tvStock.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.colorRed));
                
                // Apply opacity to image and text
                ivProduct.setAlpha(0.5f);
                tvName.setAlpha(0.6f);
                tvPrice.setAlpha(0.6f);
                
                // Disable and grey out add to cart button
                btnAddToCart.setEnabled(false);
                btnAddToCart.setAlpha(0.4f);
            } else {
                // Hide out of stock badge
                tvOutOfStock.setVisibility(View.GONE);
                tvStock.setText("Còn: " + product.getStock());
                tvStock.setTextColor(androidx.core.content.ContextCompat.getColor(context, R.color.colorGreen));
                
                // Reset opacity
                ivProduct.setAlpha(1.0f);
                tvName.setAlpha(1.0f);
                tvPrice.setAlpha(1.0f);
                
                // Enable add to cart button
                btnAddToCart.setEnabled(true);
                btnAddToCart.setAlpha(1.0f);
            }

            // Show badge based on product flags (only if not out of stock)
            if (!isOutOfStock && product.isNew()) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText("MỚI");
                tvBadge.setBackgroundResource(R.drawable.badge_new);
            } else if (!isOutOfStock && product.isHot()) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText("HOT");
                tvBadge.setBackgroundResource(R.drawable.badge_hot);
            } else {
                tvBadge.setVisibility(View.GONE);
            }

            // Load product image - support multiple images, file path and asset URL
            String imageUrl = product.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                // Build full path if it's a relative path (not starting with / or file:// or http)
                if (!imageUrl.startsWith("/") && !imageUrl.startsWith("file://") && !imageUrl.startsWith("http")) {
                    // It's a relative path like "product_1_img_0.jpg" - build full path
                    java.io.File imageFile = new java.io.File(context.getFilesDir() + "/products/" + imageUrl);
                    if (imageFile.exists()) {
                        Glide.with(context)
                            .load(imageFile)
                            .placeholder(R.drawable.ic_product_placeholder)
                            .error(R.drawable.ic_product_placeholder)
                            .centerCrop()
                            .into(ivProduct);
                    } else {
                        // Fallback to placeholder if file doesn't exist
                        ivProduct.setImageResource(R.drawable.ic_product_placeholder);
                    }
                } else if (imageUrl.startsWith("/")) {
                    // It's an absolute path
                    java.io.File imageFile = new java.io.File(imageUrl);
                    if (imageFile.exists()) {
                        Glide.with(context)
                            .load(imageFile)
                            .placeholder(R.drawable.ic_product_placeholder)
                            .error(R.drawable.ic_product_placeholder)
                            .centerCrop()
                            .into(ivProduct);
                    } else {
                        ivProduct.setImageResource(R.drawable.ic_product_placeholder);
                    }
                } else {
                    // It's a URL (file:///android_asset/ or http/https)
                    Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_product_placeholder)
                        .error(R.drawable.ic_product_placeholder)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .centerCrop()
                        .into(ivProduct);
                }
            } else {
                ivProduct.setImageResource(R.drawable.ic_product_placeholder);
            }
            
            // Update wishlist icon
            SharedPreferences prefs = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
            String userId = prefs.getString("user_id", null);
            if (userId != null && !userId.isEmpty()) {
                wishlistRepository.isInWishlist(userId, product.getId(), isInWishlist -> {
                    if (isInWishlist) {
                        // Trong wishlist: dùng filled icon màu đỏ
                        ivFavorite.setImageResource(R.drawable.ic_favorite_filled);
                        ivFavorite.clearColorFilter();
                    } else {
                        // Không trong wishlist: dùng border icon màu xám
                        ivFavorite.setImageResource(R.drawable.ic_favorite_border);
                        ivFavorite.setColorFilter(androidx.core.content.ContextCompat.getColor(context, R.color.colorTextSecondary));
                    }
                });
            } else {
                // Chưa đăng nhập: hiển thị border icon
                ivFavorite.setImageResource(R.drawable.ic_favorite_border);
                ivFavorite.setColorFilter(androidx.core.content.ContextCompat.getColor(context, R.color.colorTextSecondary));
            }
        }

        String formatPrice(double price) {
            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            return formatter.format(price);
        }

        void addToCart(Product product) {
            if (product.getStock() <= 0) {
                Toast.makeText(context, "Sản phẩm đã hết hàng", Toast.LENGTH_SHORT).show();
                return;
            }

            SharedPreferences prefs = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
            String userId = prefs.getString("user_id", null);

            // Nếu chưa đăng nhập, chuyển đến trang đăng nhập
            if (userId == null || userId.isEmpty()) {
                Toast.makeText(context, "Vui lòng đăng nhập để thêm vào giỏ hàng", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(context, LoginActivity.class);
                context.startActivity(intent);
                return;
            }

            cartRepository.addToCart(userId, product.getId(), 1, new CartRepository.OnCartCallback() {
                @Override
                public void onSuccess() {
                    Toast.makeText(context, "Đã thêm \"" + product.getName() + "\" vào giỏ hàng", Toast.LENGTH_SHORT).show();
                    // Callback để cập nhật badge
                    if (cartUpdateListener != null) {
                        cartUpdateListener.onCartUpdated();
                    }
                }
                
                @Override
                public void onFailure(Exception e) {
                    Toast.makeText(context, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        }

        void toggleWishlist(Product product) {
            SharedPreferences prefs = context.getSharedPreferences("UserPrefs", Context.MODE_PRIVATE);
            String userId = prefs.getString("user_id", null);

            if (userId == null || userId.isEmpty()) {
                Toast.makeText(context, "Vui lòng đăng nhập để sử dụng tính năng yêu thích", Toast.LENGTH_LONG).show();
                Intent intent = new Intent(context, LoginActivity.class);
                context.startActivity(intent);
                return;
            }

            wishlistRepository.isInWishlist(userId, product.getId(), isInWishlist -> {
                if (isInWishlist) {
                    // Remove from wishlist
                    wishlistRepository.removeFromWishlist(userId, product.getId(), new WishlistRepository.OnWishlistCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(context, "Đã xóa khỏi yêu thích", Toast.LENGTH_SHORT).show();
                            notifyItemChanged(getAdapterPosition());
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            Toast.makeText(context, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                } else {
                    // Add to wishlist
                    wishlistRepository.addToWishlist(userId, product.getId(), new WishlistRepository.OnWishlistCallback() {
                        @Override
                        public void onSuccess() {
                            Toast.makeText(context, "Đã thêm vào yêu thích", Toast.LENGTH_SHORT).show();
                            notifyItemChanged(getAdapterPosition());
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            Toast.makeText(context, "Lỗi: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                }
            });
        }
    }
}
