# 🔥 HƯỚNG DẪN SETUP FIREBASE CHO DỰ ÁN

## ⚠️ QUAN TRỌNG: BẠN CẦN LÀM BƯỚC NÀY TRƯỚC!

Tôi đã chuẩn bị sẵn tất cả code Firebase, nhưng bạn cần lấy file `google-services.json` thật từ Firebase Console.

---

## 📋 BƯỚC 1: TẠO FIREBASE PROJECT

1. **Truy cập Firebase Console:**
   - Vào: https://console.firebase.google.com/
   - Đăng nhập bằng Google Account

2. **Tạo Project mới:**
   - Click "Add project" (Thêm dự án)
   - Đặt tên: `EcommerceApp` (hoặc tên bạn thích)
   - Tắt Google Analytics (không bắt buộc)
   - Click "Create project"

---

## 📱 BƯỚC 2: THÊM ANDROID APP

1. **Trong Firebase Project:**
   - Click biểu tượng Android ⚙️
   - Android package name: `com.example.ecommerceapp`
   - App nickname: `EcommerceApp`
   - Skip Debug signing certificate (không cần lúc này)
   - Click "Register app"

2. **Download google-services.json:**
   - Firebase sẽ cho bạn download file `google-services.json`
   - **Thay thế** file `app/google-services.json` hiện tại bằng file vừa download
   - File hiện tại chỉ là template!

---

## 🔧 BƯỚC 3: BẬT CÁC SERVICES

### 3.1. Authentication (Xác thực người dùng)
1. Vào **Build > Authentication**
2. Click "Get started"
3. Trong tab **Sign-in method**, enable:
   - ✅ **Email/Password** (bắt buộc)
   - ✅ **Google** (optional)
   - ✅ **Facebook** (optional)

### 3.2. Cloud Firestore (Database)
1. Vào **Build > Firestore Database**
2. Click "Create database"
3. Chọn location: `asia-southeast1` (Singapore - gần VN nhất)
4. Start in **Test mode** (tạm thời - sẽ setup Security Rules sau)
5. Click "Enable"

### 3.3. Storage (Lưu ảnh)
1. Vào **Build > Storage**
2. Click "Get started"
3. Start in **Test mode**
4. Chọn location: `asia-southeast1`
5. Click "Done"

---

## 🔐 BƯỚC 4: FIRESTORE SECURITY RULES

Sau khi enable Firestore, paste Rules này vào **Firestore > Rules**:

```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    
    // Helper functions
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
    
    // Users collection
    match /users/{userId} {
      allow read: if isSignedIn();
      allow create: if isSignedIn();
      allow update: if isOwner(userId) || isAdmin();
      allow delete: if isAdmin();
    }
    
    // Products collection
    match /products/{productId} {
      allow read: if true; // Everyone can read products
      allow write: if isAdmin(); // Only admin can modify
      
      // Product images subcollection
      match /images/{imageId} {
        allow read: if true;
        allow write: if isAdmin();
      }
    }
    
    // Categories collection
    match /categories/{categoryId} {
      allow read: if true;
      allow write: if isAdmin();
    }
    
    // Cart collection
    match /carts/{userId} {
      allow read, write: if isOwner(userId);
      
      match /items/{itemId} {
        allow read, write: if isOwner(userId);
      }
    }
    
    // Wishlist collection
    match /wishlist/{userId} {
      allow read, write: if isOwner(userId);
      
      match /items/{itemId} {
        allow read, write: if isOwner(userId);
      }
    }
    
    // Orders collection
    match /orders/{orderId} {
      allow read: if isOwner(resource.data.userId) || isAdmin();
      allow create: if isSignedIn();
      allow update: if isAdmin(); // Only admin can update order status
      allow delete: if isAdmin();
      
      // Order items subcollection
      match /items/{itemId} {
        allow read: if isOwner(get(/databases/$(database)/documents/orders/$(orderId)).data.userId) || isAdmin();
        allow write: if false; // Cannot modify order items after creation
      }
    }
    
    // Reviews collection
    match /reviews/{reviewId} {
      allow read: if true; // Everyone can read reviews
      allow create: if isSignedIn();
      allow update: if isOwner(resource.data.userId) || isAdmin();
      allow delete: if isOwner(resource.data.userId) || isAdmin();
      
      // Review reactions subcollection
      match /reactions/{reactionId} {
        allow read: if true;
        allow write: if isSignedIn();
      }
    }
    
    // Shipping addresses collection
    match /users/{userId}/shipping_addresses/{addressId} {
      allow read, write: if isOwner(userId);
    }
  }
}
```

---

## 🗂️ BƯỚC 5: FIRESTORE INDEXES

Vào **Firestore > Indexes** và tạo các Composite Indexes:

### Index 1: Products by category and rating
- Collection: `products`
- Fields:
  - `category` (Ascending)
  - `rating` (Descending)

### Index 2: Orders by user and date
- Collection: `orders`
- Fields:
  - `userId` (Ascending)
  - `orderDate` (Descending)

### Index 3: Orders by status and date
- Collection: `orders`
- Fields:
  - `status` (Ascending)
  - `orderDate` (Descending)

### Index 4: Reviews by product and date
- Collection: `reviews`
- Fields:
  - `productId` (Ascending)
  - `reviewDate` (Descending)

**Lưu ý:** Firebase sẽ tự động suggest thêm indexes khi bạn chạy queries phức tạp. Click vào link suggestion để tạo!

---

## 📦 BƯỚC 6: STORAGE RULES

Vào **Storage > Rules** và paste:

```javascript
rules_version = '2';
service firebase.storage {
  match /b/{bucket}/o {
    
    // Helper functions
    function isSignedIn() {
      return request.auth != null;
    }
    
    function isAdmin() {
      return isSignedIn() && 
             firestore.get(/databases/(default)/documents/users/$(request.auth.uid)).data.role == 'admin';
    }
    
    function isValidImageType() {
      return request.resource.contentType.matches('image/.*');
    }
    
    function isValidImageSize() {
      return request.resource.size < 5 * 1024 * 1024; // 5MB max
    }
    
    // Product images - only admin can upload
    match /products/{productId}/{imageId} {
      allow read: if true;
      allow write: if isAdmin() && isValidImageType() && isValidImageSize();
    }
    
    // User avatars - users can upload their own
    match /users/{userId}/avatar.jpg {
      allow read: if true;
      allow write: if isSignedIn() && 
                     request.auth.uid == userId && 
                     isValidImageType() && 
                     isValidImageSize();
    }
    
    // Category images - only admin
    match /categories/{categoryId}.jpg {
      allow read: if true;
      allow write: if isAdmin() && isValidImageType() && isValidImageSize();
    }
    
    // Review images - users can upload
    match /reviews/{reviewId}/{imageId} {
      allow read: if true;
      allow write: if isSignedIn() && isValidImageType() && isValidImageSize();
    }
  }
}
```

---

## ✅ BƯỚC 7: VERIFY SETUP

Sau khi làm xong các bước trên:

1. ✅ File `google-services.json` thật đã thay thế file template
2. ✅ Authentication enabled (Email/Password)
3. ✅ Firestore Database created (asia-southeast1)
4. ✅ Storage enabled (asia-southeast1)
5. ✅ Security Rules đã paste
6. ✅ Indexes đã tạo (hoặc sẽ tạo theo suggestion)

---

## 🚀 BƯỚC 8: SYNC GRADLE

Sau khi có `google-services.json` thật:

```bash
# Trong Android Studio:
File > Sync Project with Gradle Files
```

Hoặc trong terminal:
```bash
cd c:\Users\MKhang\Desktop\AppV4\AppV4Backup
.\gradlew clean build
```

---

## 🔍 TROUBLESHOOTING

### Lỗi: "google-services.json is missing"
- ➡️ Đảm bảo file `google-services.json` ở đúng vị trí: `app/google-services.json`
- ➡️ Package name phải đúng: `com.example.ecommerceapp`

### Lỗi: "Failed to resolve: firebase-bom"
- ➡️ Chạy: `.\gradlew clean build --refresh-dependencies`
- ➡️ Kiểm tra internet connection

### Lỗi: "FirebaseApp is not initialized"
- ➡️ Đảm bảo `google-services.json` là file thật từ Firebase Console
- ➡️ Sync Gradle lại

---

## 📚 TÀI LIỆU THAM KHẢO

- Firebase Console: https://console.firebase.google.com/
- Firebase Android Docs: https://firebase.google.com/docs/android/setup
- Firestore Guide: https://firebase.google.com/docs/firestore
- Firebase Auth Guide: https://firebase.google.com/docs/auth/android/start

---

## 🎯 TIẾP THEO

Sau khi setup xong Firebase, báo cho tôi biết để tôi tiếp tục:
1. ✅ Tạo Repository Pattern
2. ✅ Migrate Authentication (Login/Register)
3. ✅ Migrate Products & Categories
4. ✅ Migrate Cart & Wishlist
5. ✅ Migrate Orders & Reviews

---

**Thời gian ước tính:** 15-20 phút để setup Firebase lần đầu.

**Lưu ý:** Bạn cần làm BƯỚC 1-6 này trước khi tôi có thể tiếp tục code migration!
