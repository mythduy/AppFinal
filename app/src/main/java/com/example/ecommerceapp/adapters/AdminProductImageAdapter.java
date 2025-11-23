package com.example.ecommerceapp.adapters;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.ecommerceapp.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for managing product images in admin panel
 */
public class AdminProductImageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int VIEW_TYPE_IMAGE = 0;
    private static final int VIEW_TYPE_ADD = 1;
    private static final int MAX_IMAGES = 10;
    
    private Context context;
    private List<ImageItem> images;
    private OnImageActionListener listener;

    public interface OnImageActionListener {
        void onAddImageClick();
        void onDeleteImage(int position);
        void onSetPrimaryImage(int position);
    }

    public static class ImageItem {
        public String imagePath;
        public Uri imageUri;
        public boolean isPrimary;

        public ImageItem(String imagePath, boolean isPrimary) {
            this.imagePath = imagePath;
            this.isPrimary = isPrimary;
        }

        public ImageItem(Uri imageUri, boolean isPrimary) {
            this.imageUri = imageUri;
            this.isPrimary = isPrimary;
        }
    }

    public AdminProductImageAdapter(Context context, OnImageActionListener listener) {
        this.context = context;
        this.images = new ArrayList<>();
        this.listener = listener;
    }

    public void setImages(List<ImageItem> images) {
        this.images = images != null ? images : new ArrayList<>();
        notifyDataSetChanged();
    }

    public List<ImageItem> getImages() {
        return images;
    }

    public void addImage(ImageItem image) {
        if (images.size() >= MAX_IMAGES) {
            return;
        }
        
        // If this is first image, make it primary
        if (images.isEmpty()) {
            image.isPrimary = true;
        }
        
        images.add(image);
        notifyDataSetChanged();
    }

    public void removeImage(int position) {
        if (position >= 0 && position < images.size()) {
            boolean wasPrimary = images.get(position).isPrimary;
            images.remove(position);
            
            // If removed primary image, set first as primary
            if (wasPrimary && !images.isEmpty()) {
                images.get(0).isPrimary = true;
            }
            
            notifyDataSetChanged();
        }
    }

    public void setPrimaryImage(int position) {
        // Unset all primary flags
        for (ImageItem img : images) {
            img.isPrimary = false;
        }
        
        // Set selected as primary
        if (position >= 0 && position < images.size()) {
            images.get(position).isPrimary = true;
        }
        
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position < images.size() ? VIEW_TYPE_IMAGE : VIEW_TYPE_ADD;
    }

    @Override
    public int getItemCount() {
        return images.size() < MAX_IMAGES ? images.size() + 1 : images.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_ADD) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_admin_image_add, parent, false);
            return new AddImageViewHolder(view);
        } else {
            View view = LayoutInflater.from(context).inflate(R.layout.item_admin_image, parent, false);
            return new ImageViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof ImageViewHolder) {
            ImageItem image = images.get(position);
            ((ImageViewHolder) holder).bind(image, position);
        } else if (holder instanceof AddImageViewHolder) {
            ((AddImageViewHolder) holder).bind();
        }
    }

    class ImageViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardView;
        ImageView ivImage, ivPrimaryBadge;
        MaterialButton btnDelete, btnSetPrimary;
        TextView tvPosition;

        ImageViewHolder(View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.cardImage);
            ivImage = itemView.findViewById(R.id.ivImage);
            ivPrimaryBadge = itemView.findViewById(R.id.ivPrimaryBadge);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnSetPrimary = itemView.findViewById(R.id.btnSetPrimary);
            tvPosition = itemView.findViewById(R.id.tvPosition);
        }

        void bind(ImageItem image, int position) {
            // Load image
            if (image.imagePath != null) {
                File file = new File(image.imagePath);
                Glide.with(context)
                        .load(file)
                        .centerCrop()
                        .placeholder(R.drawable.ic_product_placeholder)
                        .into(ivImage);
            } else if (image.imageUri != null) {
                Glide.with(context)
                        .load(image.imageUri)
                        .centerCrop()
                        .placeholder(R.drawable.ic_product_placeholder)
                        .into(ivImage);
            }
            
            // Show primary badge
            ivPrimaryBadge.setVisibility(image.isPrimary ? View.VISIBLE : View.GONE);
            
            // Show/hide set primary button
            btnSetPrimary.setVisibility(image.isPrimary ? View.GONE : View.VISIBLE);
            
            // Position number
            tvPosition.setText(String.valueOf(position + 1));
            
            // Highlight primary image
            cardView.setStrokeWidth(image.isPrimary ? 4 : 2);
            cardView.setStrokeColor(context.getResources().getColor(
                    image.isPrimary ? R.color.colorAccent : android.R.color.darker_gray, null));
            
            // Delete button
            btnDelete.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onDeleteImage(position);
                }
            });
            
            // Set primary button
            btnSetPrimary.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onSetPrimaryImage(position);
                }
            });
        }
    }

    class AddImageViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView cardAdd;

        AddImageViewHolder(View itemView) {
            super(itemView);
            cardAdd = itemView.findViewById(R.id.cardAdd);
        }

        void bind() {
            cardAdd.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAddImageClick();
                }
            });
        }
    }
}
