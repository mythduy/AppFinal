package com.example.ecommerceapp.adapters;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ecommerceapp.R;
import com.example.ecommerceapp.models.CartItem;
import com.example.ecommerceapp.repository.CartRepository;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.CartViewHolder> {
    private Context context;
    private List<CartItem> cartItems;
    private CartRepository cartRepository;
    private OnCartUpdateListener listener;
    private String userId;

    public interface OnCartUpdateListener {
        void onCartUpdated();
        void onSelectionChanged();
    }

    public CartAdapter(Context context, String userId, OnCartUpdateListener listener) {
        this.context = context;
        this.userId = userId;
        this.cartRepository = CartRepository.getInstance();
        this.listener = listener;
    }

    @NonNull
    @Override
    public CartViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_cart, parent, false);
        return new CartViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CartViewHolder holder, int position) {
        CartItem item = cartItems.get(position);
        holder.bind(item);
    }

    @Override
    public int getItemCount() {
        return cartItems != null ? cartItems.size() : 0;
    }

    public void updateCartItems(List<CartItem> newCartItems) {
        this.cartItems = newCartItems;
        notifyDataSetChanged();
    }

    public List<CartItem> getCartItems() {
        return cartItems;
    }

    class CartViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbSelect;
        ImageView ivProduct;
        TextView tvName, tvPrice, tvQuantity, tvTotal;
        Button btnMinus, btnPlus, btnRemove;

        CartViewHolder(@NonNull View itemView) {
            super(itemView);
            cbSelect = itemView.findViewById(R.id.cbSelect);
            ivProduct = itemView.findViewById(R.id.ivProduct);
            tvName = itemView.findViewById(R.id.tvName);
            tvPrice = itemView.findViewById(R.id.tvPrice);
            tvQuantity = itemView.findViewById(R.id.tvQuantity);
            tvTotal = itemView.findViewById(R.id.tvTotal);
            btnMinus = itemView.findViewById(R.id.btnMinus);
            btnPlus = itemView.findViewById(R.id.btnPlus);
            btnRemove = itemView.findViewById(R.id.btnRemove);
        }

        void bind(CartItem item) {
            tvName.setText(item.getProductName());
            tvPrice.setText(formatPrice(item.getProductPrice()));
            tvQuantity.setText(String.valueOf(item.getQuantity()));
            tvTotal.setText(formatPrice(item.getTotalPrice()));
            cbSelect.setChecked(item.isSelected());
            
            // Load product image with proper path handling
            String imageUrl = item.getImageUrl();
            if (imageUrl != null && !imageUrl.isEmpty()) {
                // Build full path if it's a relative path
                if (!imageUrl.startsWith("/") && !imageUrl.startsWith("file://") && !imageUrl.startsWith("http")) {
                    // Relative path - build full path
                    java.io.File imageFile = new java.io.File(context.getFilesDir() + "/products/" + imageUrl);
                    if (imageFile.exists()) {
                        com.bumptech.glide.Glide.with(context)
                            .load(imageFile)
                            .placeholder(R.drawable.ic_product_placeholder)
                            .error(R.drawable.ic_product_placeholder)
                            .centerCrop()
                            .into(ivProduct);
                    } else {
                        ivProduct.setImageResource(R.drawable.ic_product_placeholder);
                    }
                } else if (imageUrl.startsWith("/")) {
                    // Absolute path
                    java.io.File imageFile = new java.io.File(imageUrl);
                    if (imageFile.exists()) {
                        com.bumptech.glide.Glide.with(context)
                            .load(imageFile)
                            .placeholder(R.drawable.ic_product_placeholder)
                            .error(R.drawable.ic_product_placeholder)
                            .centerCrop()
                            .into(ivProduct);
                    } else {
                        ivProduct.setImageResource(R.drawable.ic_product_placeholder);
                    }
                } else {
                    // URL (file:///android_asset/ or http/https)
                    com.bumptech.glide.Glide.with(context)
                        .load(imageUrl)
                        .placeholder(R.drawable.ic_product_placeholder)
                        .error(R.drawable.ic_product_placeholder)
                        .diskCacheStrategy(com.bumptech.glide.load.engine.DiskCacheStrategy.ALL)
                        .centerCrop()
                        .into(ivProduct);
                }
            } else {
                ivProduct.setImageResource(R.drawable.ic_product_placeholder);
            }

            // Checkbox listener
            cbSelect.setOnCheckedChangeListener((buttonView, isChecked) -> {
                item.setSelected(isChecked);
                if (listener != null) {
                    listener.onSelectionChanged();
                }
            });

            btnMinus.setOnClickListener(v -> {
                int newQty = item.getQuantity() - 1;
                if (newQty > 0) {
                    cartRepository.updateCartItemQuantity(userId, item.getProductId(), newQty, new CartRepository.OnCartCallback() {
                        @Override
                        public void onSuccess() {
                            listener.onCartUpdated();
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            // Ignore error, will refresh on next load
                        }
                    });
                }
            });

            btnPlus.setOnClickListener(v -> {
                int newQty = item.getQuantity() + 1;
                cartRepository.updateCartItemQuantity(userId, item.getProductId(), newQty, new CartRepository.OnCartCallback() {
                    @Override
                    public void onSuccess() {
                        listener.onCartUpdated();
                    }
                    
                    @Override
                    public void onFailure(Exception e) {
                        // Ignore error, will refresh on next load
                    }
                });
            });

            btnRemove.setOnClickListener(v -> {
                new AlertDialog.Builder(context)
                        .setTitle("Xóa sản phẩm")
                        .setMessage("Bạn có chắc muốn xóa sản phẩm này?")
                        .setPositiveButton("Xóa", (dialog, which) -> {
                            cartRepository.removeFromCart(userId, item.getProductId(), new CartRepository.OnCartCallback() {
                                @Override
                                public void onSuccess() {
                                    listener.onCartUpdated();
                                }
                                
                                @Override
                                public void onFailure(Exception e) {
                                    // Ignore error, will refresh on next load
                                }
                            });
                        })
                        .setNegativeButton("Hủy", null)
                        .show();
            });
        }

        String formatPrice(double price) {
            NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
            return formatter.format(price);
        }
    }
}

