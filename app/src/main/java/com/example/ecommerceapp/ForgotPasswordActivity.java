package com.example.ecommerceapp;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.example.ecommerceapp.repository.UserRepository;
import com.example.ecommerceapp.utils.AppConstants;
import com.example.ecommerceapp.utils.LogUtil;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class ForgotPasswordActivity extends AppCompatActivity {
    private TextInputEditText etEmail;
    private MaterialButton btnSendOtp, btnBackToLogin;
    private UserRepository userRepository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        userRepository = UserRepository.getInstance();

        initViews();
        setupClickListeners();
        
        // Pre-fill email if provided
        String email = getIntent().getStringExtra("email");
        if (email != null && !email.isEmpty()) {
            etEmail.setText(email);
        }
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        btnSendOtp = findViewById(R.id.btnResetPassword);
        btnBackToLogin = findViewById(R.id.btnBackToLogin);
    }

    private void setupClickListeners() {
        btnSendOtp.setOnClickListener(v -> sendPasswordReset());
        
        btnBackToLogin.setOnClickListener(v -> {
            finish();
            overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
        });
    }

    private void sendPasswordReset() {
        String email = etEmail.getText().toString().trim();

        if (email.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập email", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Email không hợp lệ", Toast.LENGTH_SHORT).show();
            return;
        }

        // Show loading state
        btnSendOtp.setEnabled(false);
        btnSendOtp.setText("Đang xử lý...");

        LogUtil.d(AppConstants.TAG_OTP, "Sending password reset email to: " + email);
        
        // Use Firebase password reset
        userRepository.sendPasswordResetEmail(email)
            .addOnSuccessListener(aVoid -> {
                btnSendOtp.setEnabled(true);
                btnSendOtp.setText("Gửi mã OTP");
                
                Toast.makeText(this, "✅ Email reset mật khẩu đã được gửi! Vui lòng kiểm tra hòm thư của bạn.", Toast.LENGTH_LONG).show();
                
                LogUtil.d(AppConstants.TAG_OTP, "✅ Password reset email sent successfully");
                
                // Show success dialog
                new android.app.AlertDialog.Builder(this)
                    .setTitle("✅ Email đã gửi")
                    .setMessage("Vui lòng kiểm tra hòm thư email của bạn và làm theo hướng dẫn để reset mật khẩu.\n\n" +
                            "Lưu ý: Kiểm tra cả thư mục Spam nếu không thấy email.")
                    .setPositiveButton("OK", (dialog, which) -> {
                        finish();
                        overridePendingTransition(android.R.anim.slide_in_left, android.R.anim.slide_out_right);
                    })
                    .setCancelable(false)
                    .show();
            })
            .addOnFailureListener(e -> {
                btnSendOtp.setEnabled(true);
                btnSendOtp.setText("Gửi mã OTP");
                
                String errorMessage = "❌ Không thể gửi email reset mật khẩu";
                if (e.getMessage() != null) {
                    if (e.getMessage().contains("no user record")) {
                        errorMessage = "❌ Email không tồn tại trong hệ thống";
                    } else if (e.getMessage().contains("badly formatted")) {
                        errorMessage = "❌ Email không hợp lệ";
                    }
                }
                Toast.makeText(this, errorMessage, Toast.LENGTH_LONG).show();
                LogUtil.e(AppConstants.TAG_OTP, "Password reset failed: " + e.getMessage());
            });
    }
}
