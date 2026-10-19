# Quản lý Thiết bị Y tế

Dự án đồ án môn học. Phạm vi đích: 7 phân hệ theo hai tài liệu Word nguồn. Hiện có backend PostgreSQL và giao diện React cho đợt demo hồ sơ thiết bị–sửa chữa; chưa hoàn thành toàn bộ phần mềm.

- [Bắt đầu với backend và thử API](backend/README.md).
- [Mở giao diện và chạy demo](frontend/README.md).
- [Đưa ứng dụng lên Render và Neon](docs/11-trien-khai-render-neon.md).
- [Mục lục tài liệu dự án](docs/README.md).
- [Phân công và mốc nộp báo cáo Word](docs/08-ke-hoach-nop-bao-cao-va-demo.md).
- [Mặc định triển khai backend](docs/09-backend-dot-1.md).
- [Kết quả kiểm thử PostgreSQL](docs/testing/backend-dot-1.md).

## Chạy trên Windows

Tại thư mục dự án, mở PowerShell:

```powershell
.\scripts\start-database.ps1
.\scripts\start-backend.ps1
```

Mở [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html). Tài khoản demo và cách lấy mật khẩu riêng của máy ở hướng dẫn backend; không dùng mật khẩu thật vào dữ liệu demo hoặc báo cáo.

Giữ backend chạy, mở PowerShell thứ hai ở thư mục dự án và chạy `scripts/start-frontend.ps1`, sau đó mở [giao diện](http://127.0.0.1:5173). Nếu frontend/backend đã được bật nền, dùng trực tiếp, không chạy thêm một bản cùng cổng. Hướng dẫn lần đầu trên máy khác, đăng nhập và kịch bản trình bày ở [frontend/README.md](frontend/README.md).

Nếu máy chưa có thư mục công cụ `.tools`, chạy `scripts/setup-tools.ps1` trước và cần Internet cho lần đầu tải công cụ/thư viện. Thư mục dữ liệu local `.runtime` và file `.env.local` không được commit hoặc gửi kèm báo cáo.
