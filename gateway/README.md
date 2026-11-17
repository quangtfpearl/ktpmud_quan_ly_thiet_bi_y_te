# API Gateway của dự án Quản lý Thiết bị Y tế

Gateway độc lập dùng Spring Cloud Gateway Server Web MVC. Nó chuyển tiếp yêu cầu tới backend hiện có; không kết nối DB, không giữ khóa JWT, không thay kiểm tra quyền/phạm vi khoa ở backend. Không tách các phân hệ thành microservices.

Phiên bản khóa: Java 21, Spring Boot 3.5.16, Spring Cloud BOM 2025.0.3 (Gateway 4.3.5). Chọn cặp tương thích với nền đồ án, không dùng preview. Đối chiếu [ma trận Spring Cloud](https://github.com/spring-cloud/spring-cloud-release/wiki/Supported-Versions), [release 2025.0.3](https://spring.io/blog/2026/06/11/spring-cloud-2025-0-3-aka-northfields-has-been-released/) và [starter MVC 4.3](https://docs.spring.io/spring-cloud-gateway/reference/4.3/spring-cloud-gateway-server-webmvc/starter.html). Tài liệu release cũng nêu mốc kết thúc hỗ trợ OSS của train này; không coi bản demo được bảo đảm hỗ trợ sản xuất lâu dài. Backend hiện tại không bị nâng phiên bản framework trong lượt này.

## Chạy local

Từ thư mục `ktpmud`, backend 8080 và PostgreSQL local cần đang chạy. Nếu muốn mở toàn bộ UI qua Gateway, trước tiên build JAR chứa frontend:

```powershell
.\scripts\build-deployment.ps1
```

Script build frontend, kiểm thử/đóng gói backend và Gateway; dùng PostgreSQL kiểm thử riêng, không reset DB demo. Dừng các JAR đang chạy trước khi build lại để tránh khóa tệp trên Windows. Gateway có thể build riêng, không cần DB:

```powershell
.\scripts\build-gateway.ps1
```

Chạy backend theo hướng dẫn hiện có, sau đó mở PowerShell khác và chạy:

```powershell
.\scripts\start-gateway.ps1
```

Mở **http://127.0.0.1:8081/**. Đăng nhập tài khoản demo hiện có, mật khẩu giữ nguyên. Gateway chuyển cả HTML/JS/CSS và API tới backend, nên trình duyệt dùng một origin. Chạy nền bằng `start-gateway-background.ps1`, dừng bằng `stop-gateway.ps1`; không dừng backend hoặc DB. Script từ chối đè tiến trình khác ở cổng đã dùng.

Với frontend Vite ở 5173, proxy `/api` mặc định trỏ Gateway 8081. Có thể đặt `VITE_API_TARGET=http://127.0.0.1:8080` trước khi chạy Vite để kiểm tra trực tiếp backend. Biến chỉ dùng trong cấu hình dev server; code trình duyệt vẫn gọi `/api/v1` tương đối. Vite proxy không phải chính Gateway.

## Routing và trách nhiệm

| Đường dẫn / phương thức | Xử lý |
|---|---|
| `/api/v1/**`: GET/POST/PUT/PATCH/DELETE/OPTIONS | Chuyển đúng path/query/body/Authorization tới backend; backend quyết định 400/401/403/404/409 |
| GET `/`, `/index.html`, `/favicon.svg`, `/assets/**` | Chuyển tệp giao diện tới backend; không cho POST vào tài nguyên web |
| GET `/actuator/health` | Health riêng của tiến trình Gateway, chỉ trạng thái, không phải khẳng định DB/backend đang khỏe |
| GET `/mock/equipments` | Chỉ tồn tại khi bật profile mock, dữ liệu giả lập có đánh dấu |
| Đường dẫn khác | Không chuyển tiếp; Swagger/OpenAPI local vẫn mở trực tiếp tại backend 8080 |

Response có `X-QLTBYT-Gateway: 1` để kiểm chứng đã qua Gateway. Header không phải bằng chứng xác thực. Không ghi body/token vào log; không lưu session/cookie hoặc token trong Gateway. Cookie và Forwarded/X-Forwarded do client gửi bị loại trước routing. Authorization được giữ nguyên; Gateway không tin header người dùng/vai trò để nâng quyền.

HTTP client không lưu cookie upstream chung giữa người dùng, không tự đi theo redirect, không cấu hình retry ghi dữ liệu. Connect timeout 3 giây, response timeout 30 giây. Khi không kết nối được backend, Gateway trả 502 với `UPSTREAM_UNAVAILABLE`, không trả stack trace/URL bí mật. Những lỗi nghiệp vụ từ backend được giữ nguyên.

## Mock phục vụ yêu cầu tuần 3

```powershell
.\scripts\start-gateway.ps1 -Mock -Port 8082
```

Mở `http://127.0.0.1:8082/mock/equipments`. Response có `mock:true`, header `X-QLTBYT-Mock:true`, và cấu trúc danh sách thiết bị giả. Không đọc/ghi DB; có thể dùng khi backend chưa chạy. Đây là fixture cho frontend phát triển song song, không phải bộ giả lập toàn bộ đăng nhập/CRUD nghiệp vụ. API `/api/v1/**` vẫn là routing thật, không âm thầm đổi sang dữ liệu mock.

Profile bình thường không có endpoint mock. Không cho khởi động đồng thời `cloud,mock`. Chế độ mock chỉ bind local khi dùng script, tách rõ với bản demo thật.

## Đóng gói online

Đã có `gateway/Dockerfile`, build context là gốc repository. Dockerfile backend ở gốc được giữ để dịch vụ Render hiện tại tiếp tục hoạt động. Chưa tạo dịch vụ hoặc deploy Gateway trên Render trong phiên này.

Nếu nhóm chọn triển khai Gateway thành Web Service riêng trên Render:

1. Backend vẫn chạy như trước; không đưa `.env.local`, DB password hoặc JWT secret sang Gateway.
2. Dịch vụ Gateway dùng Dockerfile `gateway/Dockerfile`, root/build context ở gốc; profile `cloud` đã được đặt trong image.
3. Cấu hình `BACKEND_URL` bằng origin HTTP(S) của backend, ưu tiên địa chỉ nội bộ nếu hạ tầng cho phép. Không nhập `/api/v1`, user/password, query hoặc fragment. `PORT` do môi trường cấp, mặc định 10000.
4. Ở backend, cấu hình `ALLOWED_ORIGINS` đúng origin HTTPS của Gateway mới; giữ các origin khác đang thực sự dùng. Không thay bằng `*` hoặc bật cookie auth.
5. Health check của Gateway: `/actuator/health`. Phải kiểm tra thêm UI/login/API để xác nhận backend cũng chạy, vì health này chỉ báo tiến trình Gateway.
6. Truy cập link Gateway để thử đủ luồng và lỗi quyền. Link Gateway riêng sẽ khác link backend cũ; không khẳng định tự giữ nguyên tên miền Render cũ.

Backend còn URL public thì vẫn có thể được gọi trực tiếp bằng token hợp lệ. Nếu cần Gateway là điểm vào duy nhất, phải giới hạn mạng/private service cho backend theo hạ tầng triển khai; không giả vờ đã làm điều đó bằng cách giấu URL trên UI. Không bỏ kiểm tra quyền ở backend.

## Kiểm tra

`scripts/build-gateway.ps1`: test với backend stub và Gateway trên các cổng ngẫu nhiên, không dùng DB. `scripts/build-deployment.ps1`: thêm kiểm tra backend/PostgreSQL và đóng gói cả hai JAR. Kết quả thật tại [kiểm chứng Gateway](../docs/testing/gateway.md).

Chạy E2E qua Gateway sau khi backend/Gateway đã sẵn sàng:

```powershell
. .\scripts\frontend-environment.ps1
$env:E2E_BASE_URL='http://127.0.0.1:8081'
Invoke-FrontendTask 'test:e2e'
Remove-Item Env:E2E_BASE_URL
```

Chỉ chạy trên dữ liệu demo local. Các bài mới tạo dữ liệu giả `UI-E2E-*`, giữ lịch sử, không dùng Neon hoặc reset DB. Docker image và GitHub Actions cần được kiểm tra ở môi trường tương ứng; không suy ra đã deploy từ việc build JAR đạt.
