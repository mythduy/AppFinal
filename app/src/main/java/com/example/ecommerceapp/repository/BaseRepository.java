package com.example.ecommerceapp.repository;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.auth.FirebaseAuth;

/**
 * Base Repository - Provides common Firebase instances
 * All repositories extend this class to get Firebase services
 * 
 * NOTE: Firebase Storage is NOT used (no budget)
 * Images are stored as URLs in Firestore (from assets or external URLs)
 */
public abstract class BaseRepository {
    
    // Firebase instances - shared across all repositories
    protected final FirebaseFirestore db;
    protected final FirebaseAuth auth;
    
    public BaseRepository() {
        // Initialize Firebase services
        this.db = FirebaseFirestore.getInstance();
        this.auth = FirebaseAuth.getInstance();
    }
    
    /**
     * Get current logged-in user ID
     * @return User ID or null if not logged in
     */
    protected String getCurrentUserId() {
        return auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : null;
    }
    
    /**
     * Check if user is logged in
     */
    protected boolean isUserLoggedIn() {
        return auth.getCurrentUser() != null;
    }
    
    /**
     * Get Firestore instance
     */
    public FirebaseFirestore getDb() {
        return db;
    }
    
    /**
     * Get Auth instance
     */
    public FirebaseAuth getAuth() {
        return auth;
    }
}
