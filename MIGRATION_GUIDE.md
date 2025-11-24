# 🚀 Hướng Dẫn Migration Dữ Liệu SQLite → Firebase

## ✅ Cải tiến mới trong Migration Tool

### Tính năng an toàn:
1. ✅ **Kiểm tra trùng lặp** - Tự động skip sản phẩm đã tồn tại trên Firebase
2. ✅ **Validate dữ liệu** - Kiểm tra tính hợp lệ trước khi migrate
3. ✅ **Error handling** - Xử lý lỗi từng sản phẩm, không crash toàn bộ
4. ✅ **Progress tracking** - Hiển thị tiến trình chi tiết theo từng sản phẩm
5. ✅ **Delay mechanism** - Giảm tải cho Firestore (150ms giữa mỗi sản phẩm)

## 📋 Dữ liệu sẽ được migrate

**15 sản phẩm mẫu từ DatabaseHelper:**
1. Arduino Uno R3
2. Raspberry Pi 4
3. ESP32 DevKit
4. Cảm biến DHT22
5. Servo Motor SG90
6. LED RGB 5mm
7. Màn hình LCD 16x2
8. Cảm biến siêu âm HC-SR04
9. Module Relay 4 kênh
10. Breadboard 830
11. Jumper Wire
12. Nguồn 5V 2A
13. STM32 Blue Pill
14. OLED 0.96 inch
15. Module RFID RC522

## 🔧 Bước 1: Chuẩn bị Firebase Console

### A. Cập nhật Firestore Rules
1. Vào: https://console.firebase.google.com
2. Chọn project: **"app-ecormmecre"**
3. Sidebar → **"Firestore Database"** → Tab **"Rules"**
4. Paste nội dung từ file `firestore.rules`:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    // TEST MODE - Allow all read/write for 30 days
    match /{document=**} {
      allow read, write: if request.time < timestamp.date(2025, 12, 24);
    }
  }
}
```

5. Click **"Publish"** ✅
6. Đợi 10 giây để rules có hiệu lực

### B. Bật Anonymous Authentication (Tùy chọn)
1. Sidebar → **"Authentication"** → Tab **"Sign-in method"**
2. Tìm **"Anonymous"** → Click **"Enable"** → **"Save"**

⚠️ **Lưu ý**: Nếu rules đã ở Test Mode, bước B có thể bỏ qua.

## 📱 Bước 2: Chạy Migration trên App

### Option A: Migration Lần Đầu (Khuyến nghị)
```
1. Cài APK mới (đã build xong)
2. Mở app
3. Long-press (giữ lâu) logo ở MainActivity
4. Màn hình "Data Migration" xuất hiện
5. Click "Kiểm Tra Dữ Liệu" để xem trạng thái
6. Click "Migrate Sản Phẩm" hoặc "Migrate Tất Cả"
7. Đợi progress dialog chạy xong
8. Xem kết quả: "Thành công: 15, Thất bại: 0"
```

### Option B: Re-Migration (Nếu có lỗi)
```
1. Long-press logo → Data Migration
2. Click "Clear Firestore" (xóa dữ liệu cũ)
3. Xác nhận xóa
4. Click "Migrate Tất Cả"
5. Kiểm tra kết quả
```

## 🔍 Bước 3: Kiểm tra Migration thành công

### Trên App:
- ✅ Quay lại MainActivity → Sản phẩm hiển thị trong "Sản phẩm mới"
- ✅ Vào CategoriesActivity → Các danh mục có sản phẩm
- ✅ Search hoạt động
- ✅ Cart và Wishlist hoạt động

### Trên Firebase Console:
1. Firestore Database → Tab "Data"
2. Collection "products" → Kiểm tra 15 documents
3. Mỗi product có đầy đủ fields:
   - name, description, price, category
   - imageUrl, stock, rating, discount
   - featured, isNew, isHot
   - sku, warranty
   - createdAt, updatedAt

## 🐛 Xử lý lỗi

### Lỗi: "PERMISSION_DENIED"
**Nguyên nhân**: Firebase Rules chưa được publish
**Giải pháp**: 
- Kiểm tra lại Bước 1A
- Đảm bảo đã click "Publish"
- Đợi 10-30 giây

### Lỗi: "No new products to migrate"
**Nguyên nhân**: Sản phẩm đã tồn tại trên Firestore
**Giải pháp**:
- Normal! Hệ thống tự động skip duplicate
- Nếu muốn re-migrate: Dùng "Clear Firestore" trước

### Lỗi: "Không có sản phẩm nào trong SQLite"
**Nguyên nhân**: Database SQLite trống
**Giải pháp**:
- Uninstall app hoàn toàn
- Install lại APK mới
- SQLite sẽ tự động tạo 15 sản phẩm mẫu

### Migration thành công nhưng không hiển thị
**Nguyên nhân**: Cache hoặc MainActivity chưa refresh
**Giải pháp**:
- Pull down to refresh ở MainActivity
- Hoặc restart app
- Kiểm tra Logcat: filter "ProductRepository"

## 📊 Log để debug

### Logcat filters hữu ích:
```
DataMigration - Migration process
ProductRepository - Firebase query
Firestore - Firebase operations
```

### Expected logs khi thành công:
```
D/DataMigration: Found 15 products in SQLite
D/DataMigration: Found 0 existing products in Firestore
D/DataMigration: Migrating 15 new products
D/DataMigration: ✅ Migrated: Arduino Uno R3 [1/15]
D/DataMigration: ✅ Migrated: Raspberry Pi 4 [2/15]
...
D/DataMigration: ✅ Migrated: Module RFID RC522 [15/15]
```

## ⚠️ Lưu ý quan trọng

1. **Migration chỉ chạy 1 lần** - Hệ thống tự động skip duplicate
2. **Test Mode có hạn** - Rules expire ngày 24/12/2025
3. **Backup data** - Nếu có dữ liệu quan trọng, export trước khi Clear Firestore
4. **Network required** - Cần kết nối internet ổn định
5. **Battery optimization** - Tắt battery saver khi migrate

## 🔐 Sau khi Migration xong

### Cập nhật Firebase Rules về Production:
```javascript
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /products/{productId} {
      allow read: if true;
      allow write: if request.auth != null && 
                      request.auth.token.admin == true;
    }
    
    match /users/{userId} {
      allow read, write: if request.auth != null && 
                            request.auth.uid == userId;
    }
    
    // ... other collections
  }
}
```

## 📞 Support

Nếu gặp vấn đề:
1. Check Logcat với filter "DataMigration"
2. Screenshot lỗi
3. Check Firebase Console → Firestore Database → Tab "Data"

---
**Version**: 1.0
**Last Updated**: 2025-11-24
**Migration Tool**: DataMigrationHelper v2.0 (with duplicate check & validation)
