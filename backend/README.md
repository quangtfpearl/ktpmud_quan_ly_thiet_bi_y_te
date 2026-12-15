# Backend Quản lý Thiết bị Y tế

**Gateway:** đã có dịch vụ riêng ở local 8081, chuyển tới backend 8080; backend vẫn kiểm tra toàn bộ JWT/quyền/phạm vi. [Chạy Gateway](../gateway/README.md). CORS local cho phép đúng các origin 5173/8081; khi deploy Gateway riêng, backend cần ALLOWED_ORIGINS đúng URL Gateway. Không mở wildcard hoặc bỏ auth.

Bản 0.2 (01/11/2026): giữ Spring Boot 3.5.16, Java 21, PostgreSQL, JDBC, Flyway và JWT. Đã thêm các API kỹ thuật, tài sản, kho và quản trị còn thiếu sau đợt 1. Đọc [nghiệp vụ và mặc định triển khai](../docs/12-hoan-thien-nghiep-vu.md), [kiểm chứng 0.2](../docs/testing/nghiep-vu-0.2.md). V3 giữ 30 bảng nguồn, thêm 3 bảng chi tiết/ledger/audit; không reset DB. Các ghi chú “chưa có” ở cuối bản hướng dẫn cũ bên dưới là lịch sử đợt 1, được thay bằng cập nhật này.

API mới: `/api/v1/care/{warranties|maintenances|inspections}`, `/care/maintenance-logs`, `/care/due`; `/assets/{transfers|procurements|inventories|liquidations}`; `/stock/{balances|movements|allocations}`, `/stock/receipt`, `/stock/allocate`; `/administration/catalogs/{categories|device-types|units|providers|projects|supply-categories}`; `/administration/{accounts|roles|permissions|sessions|profile|password}`. Các đường dẫn sau dấu chấm phẩy vẫn có tiền tố `/api/v1`.

## Mở và chạy trên máy Windows hiện tại

**Dữ liệu trình diễn online (04/12/2026).** Đợt bổ sung đã được duyệt cho dịch vụ Render `ktpmud-demo.onrender.com`. Trong profile cloud, `OnlineHospitalDemo` nạp các khoa, máy, số dư kho và phiếu giả lập có mã danh mục riêng `BV26-`. Tài khoản demo staff được phân công thêm vào khoa Hồi sức tích cực mới. Quá trình chạy trong một giao dịch, khóa khi chạy song song và ghi sự kiện `HOSPITAL_SAMPLE_ADDED` để các lần triển khai sau giữ nguyên kết quả người dùng đã thao tác. Kiểm thử PostgreSQL bao gồm nhập lần hai trên dữ liệu đã có.

**Dữ liệu trình diễn bệnh viện.** Trên máy này, `DB_URL=jdbc:postgresql://127.0.0.1:54329/qltbyt_hospital_demo` trong `.env.local` chọn bộ dữ liệu giả lập gồm sáu khoa, hồ sơ thiết bị, sự cố và phiếu mua sắm. Khi khởi tạo database trống với `APP_DEMO_ENABLED=true`, backend nạp bộ này một lần. Khởi động lại giữ các thay đổi khi thuyết trình. Tên khoa, số máy và kinh phí là dữ liệu minh họa.

Database `qltbyt` lưu dữ liệu của các buổi làm việc và kiểm thử trước. Để mở lại bộ cũ, đổi phần tên database ở cuối `DB_URL` thành `qltbyt` rồi khởi động lại backend. Dùng bộ cũ cho các kịch bản E2E tạo khoa và thiết bị mang mã kiểm thử.

Để chuẩn bị online: [hướng dẫn Render và Neon](../docs/11-trien-khai-render-neon.md). `scripts/build-deployment.ps1` tạo JAR chứa giao diện qua Maven profile `bundle-web`; Docker dùng Spring profile `cloud` để nghe cổng Render và tắt Swagger. Cách chạy local bên dưới vẫn giữ nguyên.

Mở PowerShell tại thư mục `ktpmud`. Các công cụ đã tải vào `.tools/` của dự án, không cần cài Java/Maven toàn hệ thống cho cách chạy này.

```powershell
.\scripts\start-database.ps1
.\scripts\start-backend.ps1
```

Giữ cửa sổ backend mở. Truy cập [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) để xem và thử API. Kiểm tra dịch vụ ở [health](http://127.0.0.1:8080/actuator/health). Nếu backend đã được Codex mở nền, dùng ngay trang này; không chạy thêm một bản trên cùng cổng.

Nếu chạy trên máy khác, trước tiên chạy `scripts/setup-tools.ps1` để tải Java/Maven trong thư mục dự án; lần đầu cần Internet để Maven tải thư viện. Script PostgreSQL dùng bản binary Windows được tải cùng thư viện kiểm thử; chưa hỗ trợ cùng script trên macOS/Linux.

`start-database.ps1` dùng cổng 54329, chỉ lắng nghe `127.0.0.1`, khởi tạo DB `qltbyt` với mật khẩu ngẫu nhiên và giữ dữ liệu ở `.runtime/postgres-data`. Không xóa thư mục này nếu cần giữ dữ liệu. Cổng backend mặc định 8080, chỉ lắng nghe máy local.

## Tài khoản demo và thông tin bí mật

Lần đầu chạy script, file `.env.local` được tạo với mật khẩu và khóa ký ngẫu nhiên; file này bị Git bỏ qua. Sáu tài khoản demo thuộc năm vai trò gồm `admin`, `director`, `manager`, `manager2`, `staff`, `technician`. Mật khẩu demo là giá trị `APP_DEMO_PASSWORD` trong `.env.local`; không đưa file đó vào báo cáo, Git hoặc gửi cho người khác.

Dữ liệu demo chỉ được tạo khi `APP_DEMO_ENABLED=true` và chưa có tài khoản trong DB. Khởi động lại không xóa DB hoặc đặt lại mật khẩu. Nếu đổi `APP_DEMO_PASSWORD` sau lần seed, mật khẩu tài khoản cũ không tự thay đổi.

Đây là môi trường local để phát triển/đồ án. Không bật dữ liệu demo hoặc dùng chung mật khẩu demo khi triển khai thật. Chưa có quy trình provision tài khoản production hoặc đánh giá tải/rate limiting để coi đây là bản production.

## Thử luồng trên Swagger UI

1. Mở `POST /api/v1/auth/login`, nhập username và mật khẩu demo. Các route auth nhận JSON, không dùng cookie xác thực.
2. Sao chép `accessToken` từ response, bấm **Authorize**, dán token (không cần gõ thêm `Bearer` nếu ô Swagger đã hiển thị kiểu bearer).
3. Gọi `GET /api/v1/catalogs` và `GET /api/v1/departments` để lấy ID thật. Không giả định ID luôn bằng 1.
4. Dùng `manager` hoặc `manager2` thêm thiết bị bằng `POST /api/v1/equipments`. Lưu ID và `version` của hồ sơ.
5. Dùng `staff` báo sự cố thiết bị khoa A bằng `POST /api/v1/repair-requests`; người báo được lấy từ phiên đăng nhập, không nhận từ client.
6. Dùng `technician` gọi `/repair-requests/{id}/accept`, sau đó `/complete` với `version` mới nhận sau tiếp nhận.
7. Đọc lại `/equipments/{id}` và `/equipments/{id}/history`, kiểm tra trạng thái/dữ liệu sau khi tải lại.

Ví dụ thêm thiết bị (thay ID bằng giá trị trả về từ danh mục/khoa):

```json
{
  "code": "EQ-DEMO-003",
  "title": "Máy siêu âm demo",
  "departmentId": 1,
  "deviceId": 1,
  "model": "MODEL-DEMO",
  "firstValue": 1000000,
  "presentValue": 1000000,
  "riskLevel": "LOAI_B"
}
```

Khi sửa `PUT /equipments/{id}`, gửi các trường cần giữ cùng `version` đang có. Đây là PUT đầy đủ, không phải PATCH. Mã thiết bị và khoa không được đổi trực tiếp qua API hồ sơ; thay khoa sẽ qua phân hệ điều chuyển ở đợt tiếp theo.

Ví dụ hoàn tất sửa chữa:

```json
{
  "version": 1,
  "repairCost": 125000,
  "repairDetails": "Thay bộ nguồn và kiểm tra hoạt động",
  "resultStatus": "PHUC_HOI"
}
```

Nếu kết quả `CHUA_PHUC_HOI`, yêu cầu vẫn đóng nhưng thiết bị giữ trạng thái `HONG`. Thông số `version` phải lấy từ response thực tế; ví dụ trên không phải cam kết luôn là 1.

## Hợp đồng với frontend

- Base URL: `http://127.0.0.1:8080/api/v1`.
- Tên trường JSON camelCase; ngày thuần `YYYY-MM-DD`, thời điểm ISO 8601 có timezone.
- Route bảo vệ nhận `Authorization: Bearer <accessToken>`.
- Login/refresh trả token theo đúng hợp đồng auth; không lưu chúng trong log/ảnh báo cáo. Frontend giai đoạn này giữ token trong bộ nhớ; tải lại trang thì đăng nhập lại, chưa có cookie auto-login.
- Access token 15 phút, refresh 7 ngày; `POST /auth/refresh` nhận JSON `refreshToken`, trả cặp mới. Chỉ refresh một lần tại một thời điểm; tái dùng token cũ thu hồi cả phiên.
- Logout hoặc khóa tài khoản vô hiệu hóa phiên; backend kiểm tra tài khoản/phiên/quyền tại mỗi request.
- CORS mặc định chỉ cho `http://localhost:5173` và `http://127.0.0.1:5173`. Muốn đổi origin phải cấu hình `ALLOWED_ORIGINS`; chưa cần quyết định frontend là React để dùng REST API này.
- Danh sách thiết bị/yêu cầu dùng `page` từ 0, `size` 1–100; response `items`, `page`, `size`, `totalItems`, `totalPages`.
- Các lỗi nghiệp vụ/validation/xác thực đã xử lý có `code`, `message`, `fieldErrors`; 400 dữ liệu sai, 401 xác thực, 403 thiếu quyền, 404 không tìm thấy trong phạm vi, 409 trùng/xung đột. Frontend vẫn cần thông báo chung khi gặp 5xx hoặc lỗi kết nối bất ngờ.
- OpenAPI tự sinh: `/v3/api-docs`, `/v3/api-docs.yaml`; bản xuất cho bàn giao được lưu ở `docs/api/openapi.yaml`. Không sửa bản xuất mà quên cập nhật mã/API thực tế.

## Cấu trúc để người phụ trách backend theo dõi

`Controller` nhận HTTP/kiểm tra định dạng; `Service` kiểm tra quyền và nghiệp vụ; `common/Db` thực thi SQL có tham số trên PostgreSQL. `identity/AccessScope` giới hạn dữ liệu theo khoa. Các thao tác nhiều bảng dùng giao dịch Spring; migration nằm trong `src/main/resources/db/migration`.

Chọn Spring JDBC trong đợt đầu để câu SQL và quan hệ với schema nguồn rõ ràng; chưa dùng JPA/entity. Không có route cho phép client tự chọn tên bảng/cột để CRUD tùy ý.

## Kiểm tra và dừng

```powershell
.\scripts\test-backend.ps1
```

Kiểm thử khởi tạo PostgreSQL riêng với cổng ngẫu nhiên và DB tạm; không xóa dữ liệu demo trong `.runtime/postgres-data`. Kết quả thật xem `docs/testing/backend-dot-1.md` và báo cáo Surefire trong `backend/target/surefire-reports` sau khi chạy.

Dừng backend bằng Ctrl+C tại cửa sổ đang chạy. Với bản đã chạy nền bằng `scripts/start-backend-background.ps1`, dừng bằng `scripts/stop-backend.ps1`; script kiểm tra đúng lệnh của dự án trước khi dừng PID. Bản chạy nền dùng JAR đã đóng gói, nên sau khi sửa mã phải dừng và build lại hoặc dùng script foreground `start-backend.ps1` để biên dịch lại. Khi không dùng DB, chạy `scripts/stop-database.ps1`; script chỉ dừng cụm PostgreSQL của dự án.

## Phần còn lại

Chưa có API hoàn chỉnh cho CRUD danh mục, chỉnh vai trò, quản lý phiên qua giao diện, cơ cấu khoa nhiều tầng, bảo hành/bảo trì/kiểm định, điều chuyển, mua sắm/kiểm kê/thanh lý và kho. Schema 30 bảng là nền tảng; chi tiết kiểm kê/ledger kho cần migration bổ sung khi thực hiện. API Gateway vẫn được hoãn, frontend và báo cáo Word chưa được tạo ở bước backend này.

Từ V11, xem [hướng dẫn năm vai trò và phê duyệt](../docs/15-phan-quyen-va-phe-duyet.md).
