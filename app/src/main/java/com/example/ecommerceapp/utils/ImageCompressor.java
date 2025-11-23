package com.example.ecommerceapp.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Utility class for compressing and resizing product images
 */
public class ImageCompressor {
    private static final String TAG = "ImageCompressor";
    private static final int MAX_WIDTH = 1080;
    private static final int MAX_HEIGHT = 1080;
    private static final int JPEG_QUALITY = 85;
    
    /**
     * Compress and save image from URI
     * 
     * @param context Context
     * @param sourceUri Source image URI
     * @param productId Product ID for naming
     * @param imageIndex Image index for naming
     * @return Saved file path or null if failed
     */
    public static String compressAndSave(Context context, Uri sourceUri, int productId, int imageIndex) {
        try {
            // Create products directory if not exists
            File productsDir = new File(context.getFilesDir(), "products");
            if (!productsDir.exists()) {
                productsDir.mkdirs();
            }
            
            // Generate file name
            String fileName = String.format("product_%d_img_%d.jpg", productId, imageIndex);
            File outputFile = new File(productsDir, fileName);
            
            // Load and compress image
            Bitmap bitmap = loadAndCompressBitmap(context, sourceUri);
            if (bitmap == null) {
                Log.e(TAG, "Failed to load bitmap from URI: " + sourceUri);
                return null;
            }
            
            // Save to file
            FileOutputStream fos = new FileOutputStream(outputFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos);
            fos.flush();
            fos.close();
            
            // Recycle bitmap
            bitmap.recycle();
            
            Log.d(TAG, "Image saved successfully: " + outputFile.getAbsolutePath());
            return outputFile.getAbsolutePath();
            
        } catch (IOException e) {
            Log.e(TAG, "Error compressing image", e);
            return null;
        }
    }
    
    /**
     * Load bitmap from URI and compress to max dimensions
     */
    private static Bitmap loadAndCompressBitmap(Context context, Uri uri) {
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            if (inputStream == null) return null;
            
            // First decode to get dimensions
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(inputStream, null, options);
            inputStream.close();
            
            // Calculate inSampleSize
            options.inSampleSize = calculateInSampleSize(options, MAX_WIDTH, MAX_HEIGHT);
            
            // Decode with inSampleSize
            options.inJustDecodeBounds = false;
            inputStream = context.getContentResolver().openInputStream(uri);
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream, null, options);
            inputStream.close();
            
            if (bitmap == null) return null;
            
            // Rotate if needed based on EXIF data
            bitmap = rotateImageIfRequired(context, bitmap, uri);
            
            // Scale down if still too large
            return scaleBitmapIfNeeded(bitmap, MAX_WIDTH, MAX_HEIGHT);
            
        } catch (IOException e) {
            Log.e(TAG, "Error loading bitmap", e);
            return null;
        }
    }
    
    /**
     * Calculate sample size for decoding
     */
    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;
        
        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        
        return inSampleSize;
    }
    
    /**
     * Scale bitmap if needed to fit within max dimensions
     */
    private static Bitmap scaleBitmapIfNeeded(Bitmap bitmap, int maxWidth, int maxHeight) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        
        if (width <= maxWidth && height <= maxHeight) {
            return bitmap;
        }
        
        float scaleWidth = ((float) maxWidth) / width;
        float scaleHeight = ((float) maxHeight) / height;
        float scale = Math.min(scaleWidth, scaleHeight);
        
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        
        Bitmap scaledBitmap = Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
        
        if (scaledBitmap != bitmap) {
            bitmap.recycle();
        }
        
        return scaledBitmap;
    }
    
    /**
     * Rotate image based on EXIF orientation
     */
    private static Bitmap rotateImageIfRequired(Context context, Bitmap img, Uri selectedImage) {
        try {
            InputStream input = context.getContentResolver().openInputStream(selectedImage);
            ExifInterface ei;
            
            if (input != null) {
                ei = new ExifInterface(input);
                int orientation = ei.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                input.close();
                
                switch (orientation) {
                    case ExifInterface.ORIENTATION_ROTATE_90:
                        return rotateImage(img, 90);
                    case ExifInterface.ORIENTATION_ROTATE_180:
                        return rotateImage(img, 180);
                    case ExifInterface.ORIENTATION_ROTATE_270:
                        return rotateImage(img, 270);
                    default:
                        return img;
                }
            }
        } catch (IOException e) {
            Log.e(TAG, "Error reading EXIF data", e);
        }
        return img;
    }
    
    /**
     * Rotate bitmap by degrees
     */
    private static Bitmap rotateImage(Bitmap img, int degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree);
        Bitmap rotatedImg = Bitmap.createBitmap(img, 0, 0, img.getWidth(), img.getHeight(), matrix, true);
        img.recycle();
        return rotatedImg;
    }
    
    /**
     * Delete image file
     */
    public static boolean deleteImage(Context context, String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) {
            return false;
        }
        
        File file = new File(imagePath);
        if (file.exists()) {
            boolean deleted = file.delete();
            Log.d(TAG, "Image deleted: " + imagePath + " - " + deleted);
            return deleted;
        }
        return false;
    }
    
    /**
     * Get file size in KB
     */
    public static long getFileSizeKB(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return 0;
        }
        
        File file = new File(filePath);
        if (file.exists()) {
            return file.length() / 1024;
        }
        return 0;
    }
}
