package com.example.ecommerceapp;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ecommerceapp.models.User;
import com.example.ecommerceapp.repository.UserRepository;
import com.example.ecommerceapp.utils.AppConstants;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class RegisterActivity extends AppCompatActivity {
    private TextInputEditText etUsername, etEmail, etPassword, etConfirmPassword,
            etFullName, etPhone;
    private MaterialButton btnRegister;
    private TextView tvLogin;
    private MaterialCheckBox cbTerms;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        userRepository = UserRepository.getInstance();

        // Initialize Material Components
        etUsername = findViewById(R.id.etUsername);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        etFullName = findViewById(R.id.etFullName);
        etPhone = findViewById(R.id.etPhone);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);
        cbTerms = findViewById(R.id.cbTerms);

        // Apply animations
        applyAnimations();

        // Add password strength indicator
        addPasswordValidation();

        // Set up click listeners
        btnRegister.setOnClickListener(v -> register());
        
        tvLogin.setOnClickListener(v -> {
            finish();
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });
    }

    private void applyAnimations() {
        View headerSection = findViewById(R.id.headerSection);
        Animation fadeIn = AnimationUtils.loadAnimation(this, R.anim.fade_in_scale);
        headerSection.startAnimation(fadeIn);
    }

    private void addPasswordValidation() {
        etPassword.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String password = s.toString();
                
                // Get parent TextInputLayout
                View parent = (View) etPassword.getParent();
                if (parent != null) {
                    parent = (View) parent.getParent();
                    if (parent instanceof TextInputLayout) {
                        TextInputLayout passwordLayout = (TextInputLayout) parent;
                        
                        if (password.isEmpty()) {
                            passwordLayout.setError(null);
                            passwordLayout.setHelperText("Ít nhất 8 ký tự, có chữ HOA, chữ thường và số");
                        } else if (password.length() < AppConstants.MIN_PASSWORD_LENGTH) {
                            passwordLayout.setError("Cần thêm " + (AppConstants.MIN_PASSWORD_LENGTH - password.length()) + " ký tự");
                        } else if (!password.matches(".*[a-z].*")) {
                            passwordLayout.setError("Cần có chữ thường (a-z)");
                        } else if (!password.matches(".*[A-Z].*")) {
                            passwordLayout.setError("Cần có chữ HOA (A-Z)");
                        } else if (!password.matches(".*\\d.*")) {
                            passwordLayout.setError("Cần có số (0-9)");
                        } else if (!password.matches(AppConstants.PASSWORD_PATTERN)) {
                            passwordLayout.setError("Mật khẩu chưa đủ mạnh");
                        } else {
                            passwordLayout.setError(null);
                            passwordLayout.setHelperText("✓ Mật khẩu mạnh");
                        }
                    }
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void register() {
        String username = etUsername.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();
        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();

        // Validate all fields
        if (username.isEmpty() || email.isEmpty() || password.isEmpty() ||
                fullName.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "⚠️ Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            Animation shake = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
            btnRegister.startAnimation(shake);
            return;
        }

        // Validate email format
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "⚠️ Email không hợp lệ", Toast.LENGTH_SHORT).show();
            etEmail.requestFocus();
            return;
        }

        // Validate password strength
        if (!password.matches(AppConstants.PASSWORD_PATTERN)) {
            Toast.makeText(this, "⚠️ Mật khẩu phải có ít nhất " + AppConstants.MIN_PASSWORD_LENGTH + " ký tự, bao gồm chữ HOA, chữ thường và số", Toast.LENGTH_LONG).show();
            etPassword.requestFocus();
            return;
        }

        // Validate password match
        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "⚠️ Mật khẩu xác nhận không khớp", Toast.LENGTH_SHORT).show();
            etConfirmPassword.requestFocus();
            Animation shake = AnimationUtils.loadAnimation(this, android.R.anim.fade_in);
            etConfirmPassword.startAnimation(shake);
            return;
        }

        // Validate terms acceptance
        if (!cbTerms.isChecked()) {
            Toast.makeText(this, "⚠️ Vui lòng đồng ý với điều khoản sử dụng", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading state
        btnRegister.setEnabled(false);
        btnRegister.setText("Đang đăng ký...");

        // Register with Firebase Authentication
        userRepository.registerUser(email, password)
            .addOnSuccessListener(authResult -> {
                String userId = authResult.getUser().getUid();
                
                // Create user profile in Firestore
                userRepository.createUserProfile(userId, username, email, fullName, phone)
                    .addOnSuccessListener(aVoid -> {
                        Toast.makeText(RegisterActivity.this, "✅ Đăng ký thành công! Vui lòng đăng nhập", Toast.LENGTH_LONG).show();
                        
                        // Smooth transition back to login
                        finish();
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                    })
                    .addOnFailureListener(e -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Sign Up");
                        Toast.makeText(RegisterActivity.this, "❌ Lỗi tạo profile: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        
                        Animation shake = AnimationUtils.loadAnimation(RegisterActivity.this, android.R.anim.fade_in);
                        btnRegister.startAnimation(shake);
                    });
            })
            .addOnFailureListener(e -> {
                btnRegister.setEnabled(true);
                btnRegister.setText("Sign Up");
                
                String errorMessage = "❌ Đăng ký thất bại";
                if (e.getMessage() != null) {
                    if (e.getMessage().contains("email address is already in use")) {
                        errorMessage = "❌ Email đã được sử dụng";
                    } else if (e.getMessage().contains("weak password")) {
                        errorMessage = "❌ Mật khẩu quá yếu";
                    } else if (e.getMessage().contains("badly formatted")) {
                        errorMessage = "❌ Email không hợp lệ";
                    }
                }
                Toast.makeText(RegisterActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                
                Animation shake = AnimationUtils.loadAnimation(RegisterActivity.this, android.R.anim.fade_in);
                btnRegister.startAnimation(shake);
            });
    }
}