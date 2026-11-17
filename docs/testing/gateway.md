# Kiểm chứng API Gateway

Chạy ngày **01/11/2026**, Windows, Java 21.0.12.1. Backend PostgreSQL 14.22 giữ dữ liệu demo hiện có; integration tests backend dùng PostgreSQL tạm cổng ngẫu nhiên. Không đổi migration V1/V2/V3, không kết nối hoặc reset Neon.

| Kiểm tra thực tế | Kết quả |
|---|---|
| `scripts/build-deployment.ps1` | Frontend build, backend test/package, Gateway test/package đạt |
| Backend integration | **33 đạt**, 0 lỗi/thất bại/bỏ qua; gồm 32 ca trước và một ca CORS Gateway |
| Gateway integration + mock | **8 đạt**, 0 lỗi/thất bại/bỏ qua |
| Client auth | **5 đạt**, không lỗi |
| Edge headless qua Gateway 8081 | **6 kịch bản đạt**, 22.6 giây |
| JAR backend và Gateway | Đã đóng gói và đang chạy local, lần lượt 8080 và 8081 |
| Docker image, CI GitHub, Gateway online | Chưa build/chạy/deploy trong phiên này |

[JSON kết quả](gateway-results-2026-11-01.json) giữ tên test, số ca và SHA-256 của hai JAR. Log riêng ở `.runtime/gateway-full-build.log`, `.runtime/gateway-e2e.log`, `.runtime/gateway-client-tests.log` bị Git bỏ qua. Kết quả mới thay bằng chứng chạy bản 0.2 trực tiếp cổng 8080 cho phần tích hợp Gateway, không xóa lịch sử kiểm chứng trước.

## Gateway kiểm tra gì

`GatewayIntegrationTest` dùng một backend Tomcat stub riêng và Gateway trên các cổng ngẫu nhiên, không dùng DB:

- Giữ path, query đã encode, body, Bearer và phương thức GET/POST/PUT/PATCH/DELETE.
- Chỉ chuyển GET tài nguyên UI trong danh sách; không chuyển tệp riêng, `.env.local`, Swagger/OpenAPI hoặc actuator quản trị; POST tài nguyên web không tới upstream.
- Giữ 401/409; giữ 302 và không đi theo redirect sang đích khác; không có lượt gọi lặp trong ca redirect.
- Health là của Gateway, mock vắng mặt ở profile thường.
- Từ chối backend URL có thông tin đăng nhập, đường dẫn/query/fragment hoặc scheme không phải HTTP(S); chặn tổ hợp cloud+mock.
- Loại cookie và header Forwarded giả của client, không chia sẻ cookie upstream giữa người dùng.
- Dừng backend stub rồi gọi API: nhận 502 `UPSTREAM_UNAVAILABLE`, không nhận stack trace hoặc nội dung kết nối bí mật.

`MockIntegrationTest` chạy profile mock với backend URL không kết nối được: vẫn trả fixture có `mock:true` mà không dùng DB. Fixture chỉ dành phát triển frontend, không mô phỏng toàn bộ backend.

## Backend và trình duyệt

Ca backend CORS kiểm tra origin `http://127.0.0.1:8081` được chấp nhận và `https://evil.example` bị chặn, không bật credentials. Đã đổi tên bean thành `corsConfigurationSource` để Spring Security dùng đúng cấu hình, giữ danh sách origin cụ thể thay vì mở wildcard.

Sáu E2E chạy với **E2E_BASE_URL=http://127.0.0.1:8081**, UI và API cùng qua Gateway:

1. Thêm/sửa thiết bị, staff báo hỏng, technician xử lý và xem lịch sử/đăng xuất.
2. Đăng nhập sai, tìm kiếm rỗng, lỗi backend/thử lại và giới hạn khoa.
3. Danh mục vật tư, nhập/cấp, tồn; bảo trì, kiểm định; kiểm kê từng thiết bị rồi đóng.
4. Tạo vai trò/tài khoản, menu chỉ đọc và hồ sơ cá nhân.
5. Sửa thiết bị vẫn giữ nhà cung cấp cũ đã ngừng hoạt động.
6. Duyệt điều chuyển, xem phiên, staff chỉ thấy nghiệp vụ theo quyền và đề xuất mua sắm của khoa.

Dữ liệu tạo có nhãn `UI-E2E-*`, giữ lịch sử. Token không ghi vào log/trace/screenshot. Các lỗi tương thích Windows ban đầu được xử lý bằng Tomcat NIO2 và Apache HTTP client; không thay PostgreSQL bằng H2 hoặc bỏ ca lỗi để đạt kết quả.

## Phạm vi kết luận

Đã có bằng chứng Gateway hoạt động với ứng dụng thật tại local và fixture độc lập. Chưa xác nhận hiệu năng/p95/tải, mọi môi trường mạng hoặc mọi ngoại lệ; không suy số test thành phần trăm coverage. Không coi health Gateway UP là khẳng định backend/DB đang khỏe.

Chưa deploy Gateway, chưa tạo dịch vụ Render hoặc chạy CI. Root Dockerfile backend giữ nguyên; `gateway/Dockerfile` và job CI mới là cấu hình chuẩn bị. Backend còn URL public thì không thể coi Gateway là điểm vào duy nhất; backend tiếp tục kiểm tra JWT/quyền. Xem [hướng dẫn](../../gateway/README.md) và [IMPL-23–28](../13-api-gateway.md).
