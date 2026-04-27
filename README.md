# SmartChat Android Application

Dự án ứng dụng nhắn tin tích hợp AI (Gemini), Moments (Social Feed) và Thông báo đẩy (FCM v1).

## Hướng dẫn cài đặt để chạy Project

Vì lý do bảo mật, các file chứa API Key đã được ẩn đi. Để chạy được dự án, bạn hãy thực hiện các bước sau:

### 1. Firebase Configuration
*   Tải file `google-services.json` từ Firebase Console của bạn và bỏ vào thư mục `/app`.
*   Tải file **Service Account JSON** từ Firebase Console (Project Settings > Service Accounts) và lưu vào đường dẫn:
    `/app/src/main/assets/service-account.json`

### 2. API Keys
*   Copy file `local.properties.example` thành file `local.properties`.
*   Mở file `local.properties` và điền các mã sau:
    *   `GEMINI_API_KEY`: Lấy từ Google AI Studio.
    *   `GMAIL_ADDRESS` & `GMAIL_APP_PASSWORD`: Dùng để gửi mã OTP.
    *   `IMGBB_API_KEY`: Dùng để lưu trữ ảnh (lấy từ imgbb.com).

### 3. Build & Run
*   Mở dự án bằng Android Studio.
*   Nhấn **Sync Project with Gradle Files**.
*   Nhấn **Run** để cài đặt lên máy ảo hoặc máy thật.

---
**Lưu ý:** Tuyệt đối không push các file `.json` thật và `local.properties` thật lên GitHub công khai.
