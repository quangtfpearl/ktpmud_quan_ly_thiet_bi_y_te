# Quản lý Thiết bị Y tế

**Bản local V12** · [Hồ sơ đã xóa, khôi phục và nhập/xuất Excel](docs/17-quan-ly-may-va-excel.md) · [Quyền theo vai trò](docs/15-phan-quyen-va-phe-duyet.md). Đã gỡ toàn bộ mục Nghiệp vụ tài sản. Phiếu cấp vật tư mới chỉ cấp cho khoa. Dùng chung một ô tìm và chọn thiết bị hoặc nhân sự. Các mô tả phiên bản trước bên dưới là lịch sử.

**API Gateway:** đã thêm dịch vụ độc lập tại **http://127.0.0.1:8081/**, chuyển UI/API tới backend 8080. [Chạy và cấu hình Gateway](gateway/README.md), [kiến trúc và yêu cầu](docs/13-api-gateway.md), [kiểm chứng](docs/testing/gateway.md). Bản online cũ chưa thay đổi.

Dự án đồ án môn học. Phạm vi đích: 7 phân hệ theo hai tài liệu Word nguồn. Bản 0.2 ngày 01/11/2026 bổ sung backend và giao diện quản trị, danh mục, khoa phòng, bảo hành/bảo trì/kiểm định, điều chuyển, mua sắm, kiểm kê, thanh lý và kho. Các quy tắc mới là mặc định triển khai cần nhóm review, chưa phải nghiệm thu môn học/bệnh viện.

- [Nghiệp vụ 0.2, quyền và hướng dẫn cập nhật](docs/12-hoan-thien-nghiep-vu.md).
- [Kiểm chứng và giới hạn bản 0.2](docs/testing/nghiep-vu-0.2.md).

Bản mới đang ở local. Link Render cũ vẫn giữ nguyên phiên đã đưa lên trước đó, chỉ đổi sau khi nhóm commit/push và deploy. Không xóa Neon hoặc dữ liệu local để cập nhật.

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
