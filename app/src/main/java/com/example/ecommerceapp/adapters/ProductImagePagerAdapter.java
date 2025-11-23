package com.example.ecommerceapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.ecommerceapp.R;
import com.example.ecommerceapp.models.ProductImage;
import com.github.chrisbanes.photoview.PhotoView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for ViewPager2 to display product images with zoom support
 */
public class ProductImagePagerAdapter extends RecyclerView.Adapter<ProductImagePagerAdapter.ImageViewHolder> {
    private Context context;
    private List<ProductImage> images;
    private OnImageClickListener clickListener;

    public interface OnImageClickListener {
        void onImageClick(int position);
    }

    public ProductImagePagerAdapter(Context context) {
        this.context = context;
        this.images = new ArrayList<>();
    }

    public void setImages(List<ProductImage> images) {
        this.images = images != null ? images : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setOnImageClickListener(OnImageClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        PhotoView photoView = new PhotoView(context);
        photoView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
        photoView.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        return new ImageViewHolder(photoView);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        ProductImage image = images.get(position);
        
        // Load image with Glide
        String imageUrl = image.getImageUrl();
        
        // Check if it's a local file path
        if (imageUrl != null && imageUrl.startsWith("/")) {
            File imageFile = new File(imageUrl);
            if (imageFile.exists()) {
                Glide.with(context)
                        .load(imageFile)
                        .placeholder(R.drawable.ic_product_placeholder)
                        .error(R.drawable.ic_product_placeholder)
                        .into(holder.photoView);
            } else {
                holder.photoView.setImageResource(R.drawable.ic_product_placeholder);
            }
        } else {
            // Load from assets or URL
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_product_placeholder)
                    .error(R.drawable.ic_product_placeholder)
                    .into(holder.photoView);
        }
        
        // Click listener
        if (clickListener != null) {
            holder.photoView.setOnClickListener(v -> clickListener.onImageClick(position));
        }
    }

    @Override
    public int getItemCount() {
        return images.size();
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        PhotoView photoView;

        ImageViewHolder(PhotoView photoView) {
            super(photoView);
            this.photoView = photoView;
        }
    }
}
