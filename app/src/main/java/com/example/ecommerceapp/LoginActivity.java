package com.example.ecommerceapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.example.ecommerceapp.models.User;
import com.example.ecommerceapp.repository.UserRepository;
import com.example.ecommerceapp.utils.AppConstants;
import com.example.ecommerceapp.utils.LogUtil;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseUser;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {
    private TextInputEditText etUsername, etPassword;
    private MaterialButton btnLogin;
    private TextView tvRegister, tvForgotPassword;
    private MaterialCheckBox cbRememberMe;
    private MaterialCardView btnGoogleLogin, btnFacebookLogin;
    private CardView loginCard;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        userRepository = UserRepository.getInstance();

        // Initialize Material Components
        etUsername = findViewById(R.id.etUsername);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvRegister = findViewById(R.id.tvRegister);
        tvForgotPassword = findViewById(R.id.tvForgotPassword);
        cbRememberMe = findViewById(R.id.cbRememberMe);
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin);
        btnFacebookLogin = findViewById(R.id.btnFacebookLogin);

        // Apply animations
        applyAnimations();

        // Set up click listeners
        btnLogin.setOnClickListener(v -> login());

        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });

        tvForgotPassword.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });

        btnGoogleLogin.setOnClickListener(v -> {
            loginWithGoogle();
        });

        btnFacebookLogin.setOnClickListener(v -> {
            loginWithFacebook();
        });
    }

    private void applyAnimations() {
        // Animate card entrance
        View headerSection = findViewById(R.id.headerSection);
        if (headerSection != null) {
            Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in_scale);
            headerSection.startAnimation(fadeIn);
        }
    }

    private void login() {
        String usernameOrEmail = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (usernameOrEmail.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            // Shake animation for error
            Animation shake = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
            btnLogin.startAnimation(shake);
            return;
        }

        // Show loading state
        btnLogin.setEnabled(false);
        btnLogin.setText("Đang đăng nhập...");

        LogUtil.d(AppConstants.TAG_LOGIN, "Attempting login with: " + usernameOrEmail);
        
        // Check if input is email or username
        if (usernameOrEmail.contains("@")) {
            // Login with email
            userRepository.loginUser(usernameOrEmail, password)
                .addOnSuccessListener(authResult -> {
                    String userId = authResult.getUser().getUid();
                    LogUtil.d(AppConstants.TAG_LOGIN, "Login success - UID: " + userId);
                    
                    // Get user profile from Firestore
                    userRepository.getUserById(userId, new UserRepository.OnUserCallback() {
                        @Override
                        public void onSuccess(User user) {
                            saveUserSession(user);
                            Toast.makeText(LoginActivity.this, "Đăng nhập thành công! 🎉", Toast.LENGTH_SHORT).show();
                            navigateToMainActivity();
                        }
                        
                        @Override
                        public void onFailure(Exception e) {
                            btnLogin.setEnabled(true);
                            btnLogin.setText("Đăng nhập");
                            Toast.makeText(LoginActivity.this, "Lỗi tải thông tin: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Đăng nhập");
                    Toast.makeText(this, "❌ Sai email hoặc mật khẩu", Toast.LENGTH_SHORT).show();
                    LogUtil.e(AppConstants.TAG_LOGIN, "Login failed: " + e.getMessage());
                    
                    Animation shake = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
                    etPassword.startAnimation(shake);
                    etPassword.setText("");
                });
        } else {
            // Login with username (backward compatible)
            userRepository.loginWithUsername(usernameOrEmail, password, new UserRepository.OnUserCallback() {
                @Override
                public void onSuccess(User user) {
                    LogUtil.d(AppConstants.TAG_LOGIN, "Login success - Username: " + user.getUsername());
                    saveUserSession(user);
                    Toast.makeText(LoginActivity.this, "Đăng nhập thành công! 🎉", Toast.LENGTH_SHORT).show();
                    navigateToMainActivity();
                }
                
                @Override
                public void onFailure(Exception e) {
                    btnLogin.setEnabled(true);
                    btnLogin.setText("Đăng nhập");
                    Toast.makeText(LoginActivity.this, "❌ Sai tên đăng nhập hoặc mật khẩu", Toast.LENGTH_SHORT).show();
                    LogUtil.e(AppConstants.TAG_LOGIN, "Login failed: " + e.getMessage());
                    
                    Animation shake = AnimationUtils.loadAnimation(LoginActivity.this, android.R.anim.fade_in);
                    etPassword.startAnimation(shake);
                    etPassword.setText("");
                }
            });
        }
    }

    private void loginWithGoogle() {
        Toast.makeText(this, "Google Sign-In chưa được cấu hình 🔍", Toast.LENGTH_SHORT).show();
    }

    private void loginWithFacebook() {
        Toast.makeText(this, "Facebook Login chưa được cấu hình 👤", Toast.LENGTH_SHORT).show();
    }
    
    private void saveUserSession(User user) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        // Save Firebase UID
        FirebaseUser firebaseUser = userRepository.getCurrentFirebaseUser();
        if (firebaseUser != null) {
            editor.putString("user_id", firebaseUser.getUid());
        }
        editor.putString("username", user.getUsername());
        editor.putString("user_role", user.getRole());
        editor.putBoolean("remember_me", cbRememberMe.isChecked());
        editor.apply();
    }
    
    private void navigateToMainActivity() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}