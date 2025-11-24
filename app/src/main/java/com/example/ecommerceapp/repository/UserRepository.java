package com.example.ecommerceapp.repository;

import android.util.Log;

import com.example.ecommerceapp.models.User;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * UserRepository - Handles all Firebase operations for Users
 * Replaces DatabaseHelper user methods
 */
public class UserRepository extends BaseRepository {
    
    private static final String TAG = "UserRepository";
    private static final String COLLECTION_USERS = "users";
    
    // Singleton instance
    private static UserRepository instance;
    
    private UserRepository() {
        super();
    }
    
    public static synchronized UserRepository getInstance() {
        if (instance == null) {
            instance = new UserRepository();
        }
        return instance;
    }
    
    // ==================== AUTHENTICATION ====================
    
    /**
     * Register new user with email and password
     */
    public Task<AuthResult> registerUser(String email, String password) {
        return auth.createUserWithEmailAndPassword(email, password);
    }
    
    /**
     * Login with email and password
     */
    public Task<AuthResult> loginUser(String email, String password) {
        return auth.signInWithEmailAndPassword(email, password);
    }
    
    /**
     * Login with username (convert to email first)
     * For backward compatibility with SQLite login
     */
    public void loginWithUsername(String username, String password, OnUserCallback callback) {
        // Search for user by username to get email
        db.collection(COLLECTION_USERS)
            .whereEqualTo("username", username)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    String email = doc.getString("email");
                    if (email != null) {
                        // Login with email
                        loginUser(email, password)
                            .addOnSuccessListener(authResult -> {
                                User user = documentToUser(doc);
                                callback.onSuccess(user);
                            })
                            .addOnFailureListener(callback::onFailure);
                    } else {
                        callback.onFailure(new Exception("Email not found"));
                    }
                } else {
                    callback.onFailure(new Exception("Username không tồn tại"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Logout current user
     */
    public void logout() {
        auth.signOut();
    }
    
    /**
     * Send password reset email
     */
    public Task<Void> sendPasswordResetEmail(String email) {
        return auth.sendPasswordResetEmail(email);
    }
    
    /**
     * Get current Firebase user
     */
    public FirebaseUser getCurrentFirebaseUser() {
        return auth.getCurrentUser();
    }
    
    // ==================== USER DATA ====================
    
    /**
     * Create user profile in Firestore after registration
     */
    public Task<Void> createUserProfile(String userId, String username, String email, 
                                        String fullName, String phone) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("username", username);
        userData.put("email", email);
        userData.put("fullName", fullName != null ? fullName : "");
        userData.put("phone", phone != null ? phone : "");
        userData.put("address", "");
        userData.put("role", "user");
        userData.put("avatarUrl", "");
        userData.put("latitude", 0.0);
        userData.put("longitude", 0.0);
        userData.put("bio", "");
        userData.put("gender", "");
        userData.put("dateOfBirth", "");
        userData.put("createdAt", System.currentTimeMillis());
        
        return db.collection(COLLECTION_USERS)
                .document(userId)
                .set(userData);
    }
    
    /**
     * Get user by ID
     */
    public void getUserById(String userId, OnUserCallback callback) {
        db.collection(COLLECTION_USERS)
            .document(userId)
            .get()
            .addOnSuccessListener(doc -> {
                if (doc.exists()) {
                    User user = documentToUser(doc);
                    callback.onSuccess(user);
                } else {
                    callback.onFailure(new Exception("User not found"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get user by username
     */
    public void getUserByUsername(String username, OnUserCallback callback) {
        db.collection(COLLECTION_USERS)
            .whereEqualTo("username", username)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    User user = documentToUser(doc);
                    callback.onSuccess(user);
                } else {
                    callback.onFailure(new Exception("Username không tồn tại"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Get user by email
     */
    public void getUserByEmail(String email, OnUserCallback callback) {
        db.collection(COLLECTION_USERS)
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                if (!querySnapshot.isEmpty()) {
                    DocumentSnapshot doc = querySnapshot.getDocuments().get(0);
                    User user = documentToUser(doc);
                    callback.onSuccess(user);
                } else {
                    callback.onFailure(new Exception("Email không tồn tại"));
                }
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Check if username exists
     */
    public void checkUsernameExists(String username, OnBooleanCallback callback) {
        db.collection(COLLECTION_USERS)
            .whereEqualTo("username", username)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                callback.onResult(!querySnapshot.isEmpty());
            })
            .addOnFailureListener(e -> callback.onResult(false));
    }
    
    /**
     * Check if email exists
     */
    public void checkEmailExists(String email, OnBooleanCallback callback) {
        db.collection(COLLECTION_USERS)
            .whereEqualTo("email", email)
            .limit(1)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                callback.onResult(!querySnapshot.isEmpty());
            })
            .addOnFailureListener(e -> callback.onResult(false));
    }
    
    /**
     * Update user profile
     */
    public Task<Void> updateUserProfile(String userId, Map<String, Object> updates) {
        return db.collection(COLLECTION_USERS)
                .document(userId)
                .update(updates);
    }
    
    /**
     * Update specific user field
     */
    public Task<Void> updateUserField(String userId, String field, Object value) {
        Map<String, Object> update = new HashMap<>();
        update.put(field, value);
        return updateUserProfile(userId, update);
    }
    
    /**
     * Update user avatar URL directly
     * NOTE: Firebase Storage is not used due to budget constraints
     * Avatar should be a URL string (from assets or external source)
     * 
     * @param userId User ID
     * @param avatarUrl Avatar URL string (e.g., "file:///android_asset/avatars/default.jpg")
     */
    public Task<Void> updateUserAvatarUrl(String userId, String avatarUrl) {
        return updateUserField(userId, "avatarUrl", avatarUrl);
    }
    
    /**
     * Get all users (for admin)
     */
    public void getAllUsers(OnUsersCallback callback) {
        db.collection(COLLECTION_USERS)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<User> users = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    users.add(documentToUser(doc));
                }
                callback.onSuccess(users);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    /**
     * Delete user (for admin)
     */
    public Task<Void> deleteUser(String userId) {
        return db.collection(COLLECTION_USERS)
                .document(userId)
                .delete();
    }
    
    /**
     * Search users by name or username (for admin)
     */
    public void searchUsers(String query, OnUsersCallback callback) {
        String lowerQuery = query.toLowerCase();
        
        db.collection(COLLECTION_USERS)
            .get()
            .addOnSuccessListener(querySnapshot -> {
                List<User> users = new ArrayList<>();
                for (DocumentSnapshot doc : querySnapshot.getDocuments()) {
                    User user = documentToUser(doc);
                    String username = user.getUsername() != null ? user.getUsername().toLowerCase() : "";
                    String fullName = user.getFullName() != null ? user.getFullName().toLowerCase() : "";
                    
                    if (username.contains(lowerQuery) || fullName.contains(lowerQuery)) {
                        users.add(user);
                    }
                }
                callback.onSuccess(users);
            })
            .addOnFailureListener(callback::onFailure);
    }
    
    // ==================== HELPER METHODS ====================
    
    /**
     * Convert Firestore DocumentSnapshot to User model
     */
    private User documentToUser(DocumentSnapshot doc) {
        User user = new User();
        user.setId(doc.getId().hashCode()); // Generate numeric ID from Firebase ID
        user.setUsername(doc.getString("username"));
        user.setEmail(doc.getString("email"));
        user.setFullName(doc.getString("fullName"));
        user.setPhone(doc.getString("phone"));
        user.setAddress(doc.getString("address"));
        user.setRole(doc.getString("role"));
        user.setAvatarUrl(doc.getString("avatarUrl"));
        
        Double lat = doc.getDouble("latitude");
        Double lng = doc.getDouble("longitude");
        user.setLatitude(lat != null ? lat : 0.0);
        user.setLongitude(lng != null ? lng : 0.0);
        
        user.setBio(doc.getString("bio"));
        user.setGender(doc.getString("gender"));
        user.setDateOfBirth(doc.getString("dateOfBirth"));
        
        return user;
    }
    
    // ==================== CALLBACKS ====================
    
    public interface OnUserCallback {
        void onSuccess(User user);
        void onFailure(Exception e);
    }
    
    public interface OnUsersCallback {
        void onSuccess(List<User> users);
        void onFailure(Exception e);
    }
    
    public interface OnBooleanCallback {
        void onResult(boolean result);
    }
}
