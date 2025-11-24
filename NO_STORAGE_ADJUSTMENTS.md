# 🔥 FIREBASE MIGRATION - NO STORAGE VERSION

## ✅ ĐÃ ĐIỀU CHỈNH

### 1. Xóa Firebase Storage Dependencies
**File:** `app/build.gradle.kts`
- ❌ Đã xóa: `implementation("com.google.firebase:firebase-storage")`
- ✅ Giữ lại: Authentication, Firestore, Analytics

### 2. BaseRepository - Loại bỏ Storage
**File:** `app/src/main/java/com/example/ecommerceapp/repository/BaseRepository.java`

**Đã xóa:**
```java
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
protected final StorageReference storageRef;
this.storageRef = FirebaseStorage.getInstance().getReference();
public StorageReference getStorageRef() { return storageRef; }
```

**Kết quả:** BaseRepository chỉ còn Firestore + Auth

---

### 3. UserRepository - Thay Upload bằng URL
**File:** `app/src/main/java/com/example/ecommerceapp/repository/UserRepository.java`

**Đã xóa:**
- ❌ `uploadAvatar(userId, imageUri)` - Upload file
- ❌ `updateUserAvatar(userId, imageUri, callback)` - Upload và update
- ❌ `OnUploadCallback` interface

**Đã thêm:**
```java
/**
 * Update user avatar URL directly
 * Avatar should be a URL string (from assets or external source)
 */
public Task<Void> updateUserAvatarUrl(String userId, String avatarUrl) {
    return updateUserField(userId, "avatarUrl", avatarUrl);
}
```

**Cách dùng:**
```java
UserRepository userRepo = UserRepository.getInstance();

// Ảnh từ assets
userRepo.updateUserAvatarUrl(userId, "file:///android_asset/avatars/default.jpg");

// Ảnh từ URL external
userRepo.updateUserAvatarUrl(userId, "https://example.com/avatar.jpg");

// Ảnh từ drawable
userRepo.updateUserAvatarUrl(userId, "android.resource://com.example.ecommerceapp/drawable/avatar");
```

---

### 4. ProductRepository - Thay Upload bằng URL
**File:** `app/src/main/java/com/example/ecommerceapp/repository/ProductRepository.java`

**Đã xóa:**
- ❌ `addProductImage(productId, imageUri, displayOrder, isPrimary, callback)` - Upload file
- ❌ `OnImageUploadCallback` interface

**Đã thêm:**
```java
/**
 * Add product image with URL
 * Images should be URLs (from assets or external sources)
 */
public void addProductImageUrl(String productId, String imageUrl, int displayOrder, 
                               boolean isPrimary, OnImageCallback callback) {
    // Save URL directly to Firestore
}
```

**Cách dùng:**
```java
ProductRepository productRepo = ProductRepository.getInstance();

// Ảnh từ assets
productRepo.addProductImageUrl(productId, 
    "file:///android_asset/images/products/product1.jpg", 
    0, true, new OnImageCallback() {
        @Override
        public void onSuccess(String imageUrl) {
            // Image added
        }
        @Override
        public void onFailure(Exception e) {
            // Handle error
        }
    });
```

---

## 🎯 FIRESTORE DATA STRUCTURE (No Storage)

### Users Collection
```javascript
/users/{userId}
  {
    username: "john_doe",
    email: "john@example.com",
    fullName: "John Doe",
    phone: "+84901234567",
    address: "123 Main St, Hanoi",
    role: "user", // or "admin"
    avatarUrl: "file:///android_asset/avatars/default.jpg", // URL string
    latitude: 21.028511,
    longitude: 105.804817,
    bio: "Hello world",
    gender: "male",
    dateOfBirth: "1990-01-01",
    createdAt: 1700000000000
  }
```

### Products Collection
```javascript
/products/{productId}
  {
    name: "iPhone 15 Pro",
    description: "Latest iPhone...",
    price: 29990000,
    category: "Điện thoại",
    stock: 50,
    imageUrl: "file:///android_asset/images/products/iphone15.jpg", // Main image URL
    rating: 4.8,
    sku: "PRD-0001",
    warranty: "12 tháng",
    discount: 5.0,
    isNew: true,
    isHot: true,
    isFeatured: true,
    createdAt: 1700000000000
  }
  
  /images/{imageId}
    {
      imageUrl: "file:///android_asset/images/products/iphone15_2.jpg", // URL string
      displayOrder: 1,
      isPrimary: false,
      createdAt: 1700000000000
    }
```

### Reviews Collection
```javascript
/reviews/{reviewId}
  {
    productId: 1,
    userId: "abc123",
    rating: 5.0,
    comment: "Sản phẩm tuyệt vời!",
    reviewDate: 1700000000000,
    sellerReply: "Cảm ơn bạn!",
    replyDate: 1700000000000,
    helpfulCount: 10,
    createdAt: 1700000000000
  }
```

**Lưu ý:** 
- ✅ Tất cả ảnh lưu dạng **URL string**
- ✅ Không có file upload nào
- ✅ Ảnh có thể từ: assets, drawable, hoặc external URLs

---

## 📁 IMAGE SOURCES (Không có Storage)

### 1. Assets Folder (Recommended)
**Location:** `app/src/main/assets/images/`

**Structure:**
```
assets/
  images/
    products/
      product1.jpg
      product2.jpg
      ...
    categories/
      category1.jpg
      category2.jpg
      ...
    avatars/
      default.jpg
      male.jpg
      female.jpg
```

**URL Format:**
```java
"file:///android_asset/images/products/product1.jpg"
"file:///android_asset/images/avatars/default.jpg"
```

**Load with Glide:**
```java
Glide.with(context)
    .load("file:///android_asset/images/products/product1.jpg")
    .into(imageView);
```

---

### 2. Drawable Resources
**Location:** `app/src/main/res/drawable/`

**URL Format:**
```java
"android.resource://com.example.ecommerceapp/drawable/product_image"
```

**Load with Glide:**
```java
Glide.with(context)
    .load(R.drawable.product_image)
    .into(imageView);
```

---

### 3. External URLs
Nếu có server riêng hosting ảnh:

**URL Format:**
```java
"https://example.com/images/products/product1.jpg"
```

**Load with Glide:**
```java
Glide.with(context)
    .load("https://example.com/images/products/product1.jpg")
    .into(imageView);
```

---

## 🔧 MIGRATION STRATEGY

### Phase 1: Dùng Assets (Hiện tại)
1. ✅ Copy tất cả ảnh vào `assets/images/`
2. ✅ Lưu URL dạng `"file:///android_asset/images/..."`
3. ✅ Load với Glide

**Ưu điểm:**
- ✅ Không tốn tiền
- ✅ Load nhanh (local)
- ✅ Không cần internet

**Nhược điểm:**
- ❌ APK size lớn
- ❌ Không thể update ảnh mà không release app mới

---

### Phase 2: External Server (Sau này)
Khi có budget, host ảnh trên:
- Cloudinary (free tier: 25GB)
- ImgBB (free)
- AWS S3 (pay as you go)

**Migration:**
1. Upload ảnh lên server
2. Update Firestore URLs
3. Không cần đổi code!

---

## 🛡️ SECURITY RULES (Production Mode)

**File:** `FIRESTORE_SECURITY_RULES_PRODUCTION.md`

**Đã tạo rules chặt chẽ cho:**
- ✅ Users (chỉ đọc public, sửa của mình, admin xóa)
- ✅ Products (public đọc, admin sửa/xóa)
- ✅ Cart (chỉ truy cập của mình)
- ✅ Wishlist (chỉ truy cập của mình)
- ✅ Orders (chỉ đọc của mình, admin update status)
- ✅ Reviews (public đọc, owner sửa/xóa)
- 🔒 Deny all other collections

**Paste rules từ file:** `FIRESTORE_SECURITY_RULES_PRODUCTION.md`

---

## ✅ CHECKLIST - BẠN CẦN LÀM

### 1. Setup Firebase Console
- [ ] Vào https://console.firebase.google.com/
- [ ] Project: **app-ecormmecre** đã tạo ✅
- [ ] Authentication enabled ✅
- [ ] Firestore Database enabled ✅
- [ ] Paste Security Rules từ `FIRESTORE_SECURITY_RULES_PRODUCTION.md`
- [ ] Tạo Composite Indexes (6 cái)

### 2. Copy Images to Assets
- [ ] Tạo folder: `app/src/main/assets/images/`
- [ ] Copy ảnh products vào `assets/images/products/`
- [ ] Copy ảnh categories vào `assets/images/categories/`
- [ ] Copy ảnh avatars vào `assets/images/avatars/`

### 3. Create Admin Account
- [ ] Đăng ký user thường qua app
- [ ] Vào Firestore Console
- [ ] Tìm user trong collection `users`
- [ ] Sửa field `role` từ `"user"` → `"admin"`

### 4. Sync Gradle
- [ ] Chạy: `.\gradlew clean build --refresh-dependencies`
- [ ] Hoặc: Android Studio > File > Sync Project with Gradle Files

---

## 🚀 TIẾP THEO

Sau khi bạn:
1. ✅ Paste Security Rules vào Firestore
2. ✅ Tạo Indexes
3. ✅ Gradle sync xong

**Báo cho tôi biết, tôi sẽ bắt đầu migrate:**
- Phase 1: Authentication (LoginActivity, RegisterActivity)
- Phase 2: Products (ProductDetailActivity, ManageProductsActivity)
- Phase 3: Cart & Wishlist
- Phase 4: Orders
- Phase 5: Reviews
- Phase 6: Admin Features
- Phase 7: Xóa DatabaseHelper

---

## 📊 SUMMARY

| Aspect | Before | After |
|--------|--------|-------|
| Storage | Firebase Storage | **None** (No budget) |
| Images | Upload files | **URL strings** |
| Image Source | N/A | **Assets folder** |
| APK Size | Small | Larger (with images) |
| Cost | $$ | **FREE** ✅ |
| Security Rules | Test mode | **Production** ✅ |
| Dependencies | Auth + Firestore + Storage | Auth + Firestore ✅ |

---

**Đã điều chỉnh xong! Không có Firebase Storage! Ready để migrate!** 🔥
