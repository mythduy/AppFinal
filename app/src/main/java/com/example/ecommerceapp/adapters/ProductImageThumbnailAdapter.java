package com.example.ecommerceapp.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.ecommerceapp.R;
import com.example.ecommerceapp.models.ProductImage;
import com.google.android.material.card.MaterialCardView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for horizontal thumbnail gallery
 */
public class ProductImageThumbnailAdapter extends RecyclerView.Adapter<ProductImageThumbnailAdapter.ThumbnailViewHolder> {
    private Context context;
    private List<ProductImage> images;
    private int selectedPosition = 0;
    private OnThumbnailClickListener clickListener;

    public interface OnThumbnailClickListener {
        void onThumbnailClick(int position);
    }

    public ProductImageThumbnailAdapter(Context context) {
        this.context = context;
        this.images = new ArrayList<>();
    }

    public void setImages(List<ProductImage> images) {
        this.images = images != null ? images : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setSelectedPosition(int position) {
        int oldPosition = selectedPosition;
        selectedPosition = position;
        notifyItemChanged(oldPosition);
        notifyItemChanged(selectedPosition);
    }

    public void setOnThumbnailClickListener(OnThumbnailClickListener listener) {
        this.clickListener = listener;
    }

    @NonNull
    @Override
    public ThumbnailViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_product_thumbnail, parent, false);
        return new ThumbnailViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ThumbnailViewHolder holder, int position) {
        ProductImage image = images.get(position);
        
        // Load thumbnail
        String imageUrl = image.getImageUrl();
        if (imageUrl != null && imageUrl.startsWith("/")) {
            File imageFile = new File(imageUrl);
            if (imageFile.exists()) {
                Glide.with(context)
                        .load(imageFile)
                        .centerCrop()
                        .placeholder(R.drawable.ic_product_placeholder)
                        .into(holder.ivThumbnail);
            } else {
                holder.ivThumbnail.setImageResource(R.drawable.ic_product_placeholder);
            }
        } else {
            Glide.with(context)
                    .load(imageUrl)
                    .centerCrop()
                    .placeholder(R.drawable.ic_product_placeholder)
                    .into(holder.ivThumbnail);
        }
        
        // Highlight selected
        holder.cardView.setStrokeWidth(position == selectedPosition ? 4 : 0);
        holder.cardView.setStrokeColor(context.getResources().getColor(R.color.colorAccent, null));
        
        // Click listener
        holder.itemView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onThumbnailClick(position);
            }
        });
    }

    @Override
    public int getItemCount() {
        return images.size();
    }

    static class ThumbnailViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        ImageView ivThumbnail;

        ThumbnailViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardThumbnail);
            ivThumbnail = itemView.findViewById(R.id.ivThumbnail);
        }
    }
}
