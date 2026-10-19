# Kiểm chứng bản đóng gói triển khai

Ngày 19/10/2026. Mục tiêu: kiểm tra bản frontend và API cùng JAR trước khi người dùng đưa lên Render với PostgreSQL Neon. Đây là kiểm chứng **local**, chưa phải kết quả cloud.

## Kết quả đã chạy

| Kiểm tra | Kết quả và bằng chứng |
|---|---|
| Frontend TypeScript và Vite | Build đạt trong `scripts/build-deployment.ps1`; `.runtime/deployment-build.log` |
| Backend PostgreSQL | 18 tests, 0 failures/errors/skipped; 57,41 giây; gọi qua `scripts/test-backend.ps1 -BundleWeb`. Bằng chứng `backend/target/surefire-reports/vn.edu.qltbyt.BackendIntegrationTest.txt` và XML |
| JAR chứa UI | Package đạt; có `BOOT-INF/classes/static/index.html`, JS assets và `application-cloud.yml`; không chứa test fixture hoặc `.env.local` |
| HTTP với profile cloud | Trang gốc/JS/health trả 200; API chưa đăng nhập và `/.env.local` trả 401; Swagger/OpenAPI trả 404 do đã tắt. Log `.runtime/deployment-http.log` |
| Trình duyệt trên JAR | 2 E2E đạt, 0 thất bại, tổng 19,8 giây; Edge headless gọi `http://127.0.0.1:18080` qua `E2E_BASE_URL`; log `.runtime/deployment-e2e.log` |

Bộ 18 test backend gồm 17 test cũ và test mới `servesOnlyExplicitReadOnlyWebAssetsWithoutOpeningPrivateApi`: GET tệp UI test public được phép, tệp ngoài whitelist và API vẫn bị bảo vệ, POST vào asset không được công khai. DB tích hợp là PostgreSQL thật 14.22, tách khỏi DB demo persistent. Không có migration hoặc thay đổi quy tắc nghiệp vụ trong lượt này.

Hai E2E chạy lại toàn bộ luồng tạo/sửa thiết bị, đổi vai trò, báo hỏng, tiếp nhận/hoàn tất, lịch sử, giới hạn khoa, đăng xuất và lỗi UI. DB demo ban đầu đang tắt khiến lần thử JAR đầu không khởi động; đã bật lại PostgreSQL bằng script hiện có, giữ dữ liệu, rồi kiểm tra lại thành công. E2E sinh thêm hồ sơ `UI-E2E-*`, giữ lịch sử. Sau kiểm tra, dừng riêng tiến trình JAR thử nghiệm cổng 18080; không dừng các dịch vụ khác của người dùng.

## Chưa kiểm chứng

- Máy không có Docker CLI/engine, do đó **chưa build/run image Docker**. Tag và digest image chính thức đã được tra trên Docker Hub; không coi đó là kiểm thử container. Render sẽ là nơi kiểm chứng bước build Linux/container.
- Chưa dùng secret Neon, chưa chạy migration trên Neon, chưa xác nhận phiên bản PostgreSQL cloud, TLS hoặc cold start thực tế. Chưa tạo Render Web Service và chưa có URL online.
- Không đo coverage, tải, hiệu năng hoặc kiểm thử bảo mật đầy đủ. Gói cloud không tự được coi là production-ready.
- Các kết quả 17 backend tests và 2 E2E trong báo cáo ngày 18/10 là lịch sử; lượt này bổ sung kết quả 18 backend và chạy lại 2 E2E trên bản đóng gói. Không cộng số test của hai lần chạy thành độ phủ.

Hướng dẫn và biến môi trường: [Render và Neon](../11-trien-khai-render-neon.md). Mã nguồn và log không chứa mật khẩu online; việc nhập secret sẽ do người dùng thực hiện trên Render.
