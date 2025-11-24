package com.example.ecommerceapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ecommerceapp.adapters.OrderDetailAdapter;
import com.example.ecommerceapp.models.Order;
import com.example.ecommerceapp.models.OrderItem;
import com.example.ecommerceapp.repository.OrderRepository;
import com.google.android.material.button.MaterialButton;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class OrderDetailActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private TextView tvOrderId, tvOrderDate, tvOrderStatus, tvShippingAddress, tvPaymentMethod;
    private TextView tvSubtotal, tvShipping, tvTotal, tvCancelledReason;
    private RecyclerView rvOrderItems;
    private MaterialButton btnCancelOrder;
    private androidx.cardview.widget.CardView layoutCancelledReason;
    private OrderDetailAdapter adapter;
    private OrderRepository orderRepository;
    private String orderId;
    private String userId;
    private Order currentOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        // Get Firebase user ID
        com.google.firebase.auth.FirebaseUser firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser();
        if (firebaseUser != null) {
            userId = firebaseUser.getUid();
        }

        orderRepository = OrderRepository.getInstance();
        orderId = getIntent().getStringExtra("order_id");

        initViews();
        setupToolbar();
        setupRecyclerView();
        loadOrderDetails();
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        tvOrderId = findViewById(R.id.tvOrderId);
        tvOrderDate = findViewById(R.id.tvOrderDate);
        tvOrderStatus = findViewById(R.id.tvOrderStatus);
        tvShippingAddress = findViewById(R.id.tvShippingAddress);
        tvPaymentMethod = findViewById(R.id.tvPaymentMethod);
        tvSubtotal = findViewById(R.id.tvSubtotal);
        tvShipping = findViewById(R.id.tvShipping);
        tvTotal = findViewById(R.id.tvTotal);
        tvCancelledReason = findViewById(R.id.tvCancelledReason);
        layoutCancelledReason = findViewById(R.id.layoutCancelledReason);
        btnCancelOrder = findViewById(R.id.btnCancelOrder);
        rvOrderItems = findViewById(R.id.rvOrderItems);
        
        if (btnCancelOrder != null) {
            btnCancelOrder.setOnClickListener(v -> showCancelOrderDialog());
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Chi tiết đơn hàng");
        }
    }

    private void setupRecyclerView() {
        rvOrderItems.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderDetailAdapter(this);
        rvOrderItems.setAdapter(adapter);
    }

    private void loadOrderDetails() {
        if (orderId == null || orderId.isEmpty()) {
            Toast.makeText(this, "Không tìm thấy đơn hàng", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        
        orderRepository.getOrderById(orderId, new OrderRepository.OnOrderCallback() {
            @Override
            public void onSuccess(Order order) {
                currentOrder = order;
                tvOrderId.setText("Đơn hàng #" + currentOrder.getId());
                tvOrderDate.setText(currentOrder.getOrderDate());
                tvOrderStatus.setText(currentOrder.getStatusDisplay());
                tvShippingAddress.setText(currentOrder.getShippingAddress());
                tvPaymentMethod.setText(currentOrder.getPaymentMethod());
                
                double subtotal = currentOrder.getTotalAmount();
                double shipping = 0; // Phí ship = 0
                double total = subtotal + shipping;
                
                tvSubtotal.setText(formatPrice(subtotal));
                tvShipping.setText(formatPrice(shipping));
                tvTotal.setText(formatPrice(total));
                
                // Show/Hide cancel button based on status
                if (btnCancelOrder != null) {
                    if (Order.STATUS_PENDING.equals(currentOrder.getStatus())) {
                        btnCancelOrder.setVisibility(View.VISIBLE);
                    } else {
                        btnCancelOrder.setVisibility(View.GONE);
                    }
                }
                
                // Show cancelled reason if order was cancelled
                if (Order.STATUS_CANCELLED.equals(currentOrder.getStatus()) && 
                    currentOrder.getCancelledReason() != null && 
                    !currentOrder.getCancelledReason().isEmpty()) {
                    if (layoutCancelledReason != null && tvCancelledReason != null) {
                        layoutCancelledReason.setVisibility(View.VISIBLE);
                        tvCancelledReason.setText(currentOrder.getCancelledReason());
                    }
                } else {
                    if (layoutCancelledReason != null) {
                        layoutCancelledReason.setVisibility(View.GONE);
                    }
                }
                
                // Load order items
                loadOrderItems();
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(OrderDetailActivity.this, 
                    "Lỗi tải đơn hàng: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }
    
    private void loadOrderItems() {
        orderRepository.getOrderItems(orderId, new OrderRepository.OnOrderItemsCallback() {
            @Override
            public void onSuccess(List<OrderItem> items) {
                adapter.updateOrderItems(items);
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(OrderDetailActivity.this, 
                    "Lỗi tải chi tiết đơn hàng: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }
    
    private void showCancelOrderDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_cancel_order, null);
        RadioGroup rgReason = dialogView.findViewById(R.id.rgReason);
        EditText etOtherReason = dialogView.findViewById(R.id.etOtherReason);
        RadioButton rbOther = dialogView.findViewById(R.id.rbOther);
        
        rgReason.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbOther) {
                etOtherReason.setVisibility(View.VISIBLE);
                etOtherReason.requestFocus();
            } else {
                etOtherReason.setVisibility(View.GONE);
            }
        });
        
        new AlertDialog.Builder(this)
            .setTitle("Hủy đơn hàng")
            .setView(dialogView)
            .setPositiveButton("Xác nhận hủy", (dialog, which) -> {
                int selectedId = rgReason.getCheckedRadioButtonId();
                if (selectedId == -1) {
                    Toast.makeText(this, "Vui lòng chọn lý do hủy đơn", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                String reason;
                if (selectedId == R.id.rbOther) {
                    reason = etOtherReason.getText().toString().trim();
                    if (reason.isEmpty()) {
                        Toast.makeText(this, "Vui lòng nhập lý do hủy", Toast.LENGTH_SHORT).show();
                        return;
                    }
                } else {
                    RadioButton selectedButton = dialogView.findViewById(selectedId);
                    reason = selectedButton.getText().toString();
                }
                
                cancelOrder(reason);
            })
            .setNegativeButton("Đóng", null)
            .show();
    }
    
    private void cancelOrder(String reason) {
        orderRepository.cancelOrderWithCallback(orderId, reason, new OrderRepository.OnCancelCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(OrderDetailActivity.this, "✅ Đã hủy đơn hàng", Toast.LENGTH_SHORT).show();
                loadOrderDetails(); // Reload to show updated status
            }

            @Override
            public void onFailure(Exception e) {
                Toast.makeText(OrderDetailActivity.this, 
                    "❌ Lỗi khi hủy đơn hàng: " + e.getMessage(), 
                    Toast.LENGTH_SHORT).show();
            }
        });
    }

    private String formatPrice(double price) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(new Locale("vi", "VN"));
        return formatter.format(price);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
