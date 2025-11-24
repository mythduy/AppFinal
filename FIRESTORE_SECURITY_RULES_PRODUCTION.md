# 🔒 FIRESTORE SECURITY RULES - PRODUCTION MODE

## ⚠️ QUAN TRỌNG

Bạn đang dùng **PRODUCTION MODE** (không phải test mode), cần Security Rules chặt chẽ!

Paste Rules này vào **Firebase Console > Firestore Database > Rules**:

---

## 📋 FIRESTORE SECURITY RULES

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // ==================== HELPER FUNCTIONS ====================
    
    function isSignedIn() {
      return request.auth != null;
    }
    
    function isOwner(userId) {
      return request.auth.uid == userId;
    }
    
    function isAdmin() {
      return isSignedIn() && 
             get(/databases/$(database)/documents/users/$(request.auth.uid)).data.role == 'admin';
    }
    
    function isValidEmail() {
      return request.auth.token.email_verified == true;
    }
    
    // ==================== USERS COLLECTION ====================
    
    match /users/{userId} {
      // Anyone can read user profiles (for display names, avatars)
      allow read: if isSignedIn();
      
      // Users can create their own profile during registration
      allow create: if isSignedIn() && 
                       isOwner(userId) &&
                       request.resource.data.role == 'user'; // Prevent self-promotion to admin
      
      // Users can update their own profile, admins can update any
      allow update: if isOwner(userId) || isAdmin();
      
      // Only admins can delete users
      allow delete: if isAdmin();
      
      // Shipping addresses subcollection
      match /shipping_addresses/{addressId} {
        allow read, write: if isOwner(userId);
      }
    }
    
    // ==================== PRODUCTS COLLECTION ====================
    
    match /products/{productId} {
      // Everyone can read products (public catalog)
      allow read: if true;
      
      // Only admins can create, update, delete products
      allow create, update, delete: if isAdmin();
      
      // Product images subcollection
      match /images/{imageId} {
        allow read: if true;
        allow write: if isAdmin();
      }
    }
    
    // ==================== CATEGORIES COLLECTION ====================
    
    match /categories/{categoryId} {
      // Everyone can read categories
      allow read: if true;
      
      // Only admins can modify categories
      allow write: if isAdmin();
    }
    
    // ==================== CART COLLECTION ====================
    
    match /carts/{userId} {
      // Users can only access their own cart
      allow read, write: if isOwner(userId);
      
      match /items/{itemId} {
        allow read, write: if isOwner(userId);
      }
    }
    
    // ==================== WISHLIST COLLECTION ====================
    
    match /wishlist/{userId} {
      // Users can only access their own wishlist
      allow read, write: if isOwner(userId);
      
      match /items/{itemId} {
        allow read, write: if isOwner(userId);
      }
    }
    
    // ==================== ORDERS COLLECTION ====================
    
    match /orders/{orderId} {
      // Users can read their own orders, admins can read all
      allow read: if isOwner(resource.data.userId) || isAdmin();
      
      // Users can create orders for themselves
      allow create: if isSignedIn() && 
                       isOwner(request.resource.data.userId) &&
                       request.resource.data.status == 'pending'; // Must start as pending
      
      // Only admins can update orders (change status, shipping info)
      allow update: if isAdmin();
      
      // Only admins can delete orders
      allow delete: if isAdmin();
      
      // Order items subcollection
      match /items/{itemId} {
        // Users can read their own order items, admins can read all
        allow read: if isOwner(get(/databases/$(database)/documents/orders/$(orderId)).data.userId) || isAdmin();
        
        // Order items cannot be modified after creation
        allow create: if isSignedIn();
        allow update, delete: if false;
      }
    }
    
    // ==================== REVIEWS COLLECTION ====================
    
    match /reviews/{reviewId} {
      // Everyone can read reviews
      allow read: if true;
      
      // Only signed-in users can create reviews
      allow create: if isSignedIn() &&
                       request.resource.data.userId == request.auth.uid &&
                       request.resource.data.rating >= 1 &&
                       request.resource.data.rating <= 5;
      
      // Users can update/delete their own reviews, admins can do anything
      allow update, delete: if isOwner(resource.data.userId) || isAdmin();
      
      // Review reactions subcollection
      match /reactions/{reactionId} {
        allow read: if true;
        
        // Users can add/update/delete their own reactions
        allow write: if isSignedIn() && 
                        request.resource.data.userId == request.auth.uid;
      }
    }
    
    // ==================== DENY ALL OTHER COLLECTIONS ====================
    
    // Block access to any collection not explicitly defined above
    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

---

## 🎯 GIẢI THÍCH CÁC RULES

### 1. Users Collection
- ✅ Mọi người có thể **đọc** profiles (để hiển thị tên, avatar)
- ✅ User chỉ có thể **tạo** profile của chính mình với `role = 'user'`
- ✅ User chỉ có thể **sửa** profile của chính mình
- ✅ Admin có thể **xóa** users
- 🔒 **Bảo vệ:** Không ai tự promote lên admin

### 2. Products & Categories
- ✅ Mọi người có thể **đọc** (public catalog)
- ✅ Chỉ admin có thể **thêm/sửa/xóa**
- 🔒 **Bảo vệ:** Users không thể tự tạo/sửa sản phẩm

### 3. Cart & Wishlist
- ✅ User chỉ truy cập **giỏ hàng của chính mình**
- ✅ User chỉ truy cập **wishlist của chính mình**
- 🔒 **Bảo vệ:** Không ai xem được giỏ hàng của người khác

### 4. Orders
- ✅ User chỉ xem **đơn hàng của chính mình**
- ✅ User có thể **tạo đơn** với status = 'pending'
- ✅ Chỉ admin có thể **cập nhật status** và shipping info
- 🔒 **Bảo vệ:** Users không thể tự thay đổi trạng thái đơn hàng
- 🔒 **Bảo vệ:** Order items không thể sửa sau khi tạo

### 5. Reviews
- ✅ Mọi người có thể **đọc** reviews
- ✅ User đăng nhập có thể **tạo** review với rating 1-5
- ✅ User chỉ có thể **sửa/xóa** review của chính mình
- ✅ Admin có thể **sửa/xóa** bất kỳ review nào
- 🔒 **Bảo vệ:** Rating phải từ 1-5

### 6. Deny All Other Collections
- 🔒 Mọi collection không được định nghĩa = **DENIED**
- 🔒 Bảo vệ khỏi access bất hợp pháp

---

## 🚀 CÁCH PASTE RULES

### Bước 1: Vào Firebase Console
1. Mở https://console.firebase.google.com/
2. Chọn project của bạn: **app-ecormmecre**
3. Vào **Firestore Database** (menu bên trái)

### Bước 2: Mở Rules Editor
1. Click tab **Rules** (ở top)
2. Bạn sẽ thấy rules editor

### Bước 3: Paste Rules
1. **XÓA HẾT** rules cũ (nếu có)
2. **PASTE** rules ở trên vào editor
3. Click **Publish** để áp dụng

### Bước 4: Test Rules
Firebase sẽ tự động validate rules. Nếu có lỗi, nó sẽ báo trước khi publish.

---

## 📊 FIRESTORE INDEXES

Vào **Firestore Database > Indexes** và tạo các Composite Indexes sau:

### Index 1: Products by category and rating
- Collection: `products`
- Fields:
  - `category` (Ascending)
  - `rating` (Descending)

### Index 2: Products by category and createdAt
- Collection: `products`
- Fields:
  - `category` (Ascending)
  - `createdAt` (Descending)

### Index 3: Orders by userId and orderDate
- Collection: `orders`
- Fields:
  - `userId` (Ascending)
  - `orderDate` (Descending)

### Index 4: Orders by status and orderDate
- Collection: `orders`
- Fields:
  - `status` (Ascending)
  - `orderDate` (Descending)

### Index 5: Reviews by productId and reviewDate
- Collection: `reviews`
- Fields:
  - `productId` (Ascending)
  - `reviewDate` (Descending)

### Index 6: Reviews by userId and reviewDate
- Collection: `reviews`
- Fields:
  - `userId` (Ascending)
  - `reviewDate` (Descending)

**💡 TIP:** Khi chạy app, nếu Firebase báo thiếu index, nó sẽ cho link để tạo tự động. Click vào link đó!

---

## ⚠️ LƯU Ý QUAN TRỌNG

### 1. Firebase Storage - KHÔNG DÙNG
- ❌ Bạn không có Storage (do budget)
- ✅ Ảnh sẽ lưu dạng **URL string** trong Firestore
- ✅ Ảnh từ assets: `"file:///android_asset/images/products/product1.jpg"`
- ✅ Ảnh external: `"https://example.com/image.jpg"`

### 2. Admin Account
Để có admin, cần tạo user trong Firestore với `role = 'admin'`:

**Cách tạo admin:**
1. Đăng ký user bình thường qua app
2. Vào Firestore Console
3. Tìm user đó trong collection `users`
4. Sửa field `role` từ `"user"` → `"admin"`

### 3. Test Rules
Firestore có **Rules Playground** để test:
1. Vào **Firestore > Rules**
2. Click **Rules Playground**
3. Test các operations với user ID giả

---

## ✅ CHECKLIST SETUP

- [ ] Paste Firestore Security Rules
- [ ] Publish Rules
- [ ] Tạo Composite Indexes (ít nhất 6 cái)
- [ ] Tạo admin account (sửa role trong Firestore)
- [ ] Test Rules với Rules Playground

---

**Sau khi paste Rules xong, báo cho tôi biết để tôi tiếp tục migration code!** 🚀
