package com.example.ecommerceapp.utils;

/**
 * Application constants
 */
public class AppConstants {
    // OTP Configuration
    public static final int OTP_MIN_VALUE = 100000;
    public static final int OTP_MAX_VALUE = 999999;
    public static final long OTP_TIMEOUT_MS = 5 * 60 * 1000; // 5 minutes
    public static final long OTP_TIMER_INTERVAL_MS = 1000; // 1 second
    public static final int OTP_RESEND_COOLDOWN_SECONDS = 60;
    
    // Password Configuration
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 32;
    // Pattern: At least 8 characters, must contain uppercase, lowercase, and number
    public static final String PASSWORD_PATTERN = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,}$";
    
    // Email Configuration
    public static final int EMAIL_CONNECTION_TIMEOUT_MS = 10000; // 10 seconds
    public static final int EMAIL_SEND_TIMEOUT_MS = 10000; // 10 seconds
    
    // Logging
    public static final boolean DEBUG_MODE = true; // TODO: Set false for production
    
    // Log Tags
    public static final String TAG_EMAIL = "EMAIL_DEBUG";
    public static final String TAG_EMAIL_ERROR = "EMAIL_ERROR";
    public static final String TAG_LOGIN = "LOGIN_DEBUG";
    public static final String TAG_OTP = "OTP_VERIFY";
    public static final String TAG_DB_LOGIN = "DB_LOGIN";
    public static final String TAG_DB_UPDATE = "DB_UPDATE";
    
    // SharedPreferences Keys
    public static final String PREF_USER_ID = "user_id";
    public static final String PREF_USERNAME = "username";
    public static final String PREF_USER_ROLE = "user_role";
    public static final String PREF_REMEMBER_ME = "remember_me";
    
    /**
     * Safely get user ID from SharedPreferences, handling type mismatch errors
     * @param prefs SharedPreferences instance
     * @return user ID or -1 if not found or error
     */
    public static int getSafeUserId(android.content.SharedPreferences prefs) {
        try {
            return prefs.getInt(PREF_USER_ID, -1);
        } catch (ClassCastException e) {
            // Handle type mismatch - clear corrupted data
            LogUtil.e("AppConstants", "SharedPreferences type mismatch for user_id, clearing...", e);
            clearUserSession(prefs);
            return -1;
        }
    }
    
    /**
     * Clear user session from SharedPreferences
     * @param prefs SharedPreferences instance
     */
    public static void clearUserSession(android.content.SharedPreferences prefs) {
        prefs.edit()
            .remove(PREF_USER_ID)
            .remove(PREF_USERNAME)
            .remove(PREF_USER_ROLE)
            .remove(PREF_REMEMBER_ME)
            .apply();
    }
    
    private AppConstants() {
        // Prevent instantiation
    }
}
