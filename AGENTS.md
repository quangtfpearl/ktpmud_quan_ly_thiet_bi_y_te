# Quy ước làm việc trong dự án Quản lý Thiết bị Y tế

## Cập nhật mật khẩu tài khoản online 18/11/2026

- Người dùng yêu cầu đồng bộ mật khẩu tất cả tài khoản online. Có thêm `PUT /api/v1/administration/accounts/{id}/password`, chỉ ADMIN có USER_MANAGE được gọi. Endpoint nhận newPassword, thu hồi toàn bộ phiên của tài khoản đích, giữ vai trò/trạng thái khóa và ghi PASSWORD_RESET không chứa secret.
- Mật khẩu tài khoản đã tạo cần cập nhật qua API. Biến APP_DEMO_PASSWORD chỉ dùng khi seed DB mới. Tệp `.runtime/render-secrets.txt` được bỏ qua bởi Git và lưu cấu hình demo theo yêu cầu người dùng.

## Cập nhật Gateway 01/11/2026 (lượt tiếp theo)

- Người dùng đã yêu cầu triển khai API Gateway sau khi đối chiếu SRC-01; quyết định hoãn Gateway trước đó được thay thế. Đọc `gateway/README.md`, `docs/13-api-gateway.md`, `docs/testing/gateway.md`. Không tự suy ra các thành phần mobile/cache/broker đã được miễn hoặc cần triển khai thêm.
- Gateway riêng local 8081 → backend 8080, không DB/JWT secret; backend giữ auth/phạm vi/transaction. Mock có đánh dấu, chỉ profile mock, không chạy cloud+mock. Giữ whitelist đường dẫn và không chia sẻ cookie/upstream redirects.
- Vite proxy mặc định trỏ Gateway 8081; có thể override VITE_API_TARGET khi debug trực tiếp. Root Dockerfile backend giữ nguyên, Gateway có Dockerfile riêng; chưa deploy/push trong lượt này.

## Hiện trạng bổ sung 01/11/2026

- Người dùng đã yêu cầu tiếp tục hoàn thiện mã. Bản 0.2 bổ sung API/UI cho các phân hệ còn thiếu; đọc `docs/12-hoan-thien-nghiep-vu.md` và `docs/testing/nghiep-vu-0.2.md` trước thay đổi. IMPL-13–22 vẫn là mặc định cần review, không tự đóng Q-05/Q-09/Q-10/Q-11/Q-12/Q-16.
- Link Render cũ đã được người dùng xác nhận sử dụng được. Mã mới chỉ kiểm tra local, chưa commit/push/deploy trong lượt 01/11; không tự sửa/reset Neon.
- V3 đã áp dụng vào DB demo local ngày 01/11; không sửa V3 nữa. Thêm migration mới khi đổi schema. Giữ 30 bảng nguồn, cộng inventory_items/stock_movements/operation_events.
- Kho khóa số dư và giữ ledger, không sửa/xóa bút toán. Phiếu duyệt lấy actor từ phiên; kiểm kê snapshot không tự cập nhật tài sản, không sửa kết quả sau đóng. Giữ version và lịch sử.
- Danh mục quyền server định nghĩa, chỉ ADMIN sửa vai trò/quyền; giữ ít nhất một ADMIN hoạt động. Cấu hình CI mới chưa phải bằng chứng CI đã chạy.

## Phạm vi và nguồn

- Yêu cầu trực tiếp của người dùng trong phiên làm việc được ưu tiên. Ngày 18/10/2026 người dùng đã yêu cầu code backend rồi làm frontend demo; triển khai cả hai đã được cho phép, không yêu cầu xác nhận lại vì giai đoạn tài liệu cũ.
- Đọc `docs/README.md`, `docs/06-thong-tin-can-xac-nhan.md` và tài liệu liên quan trước công việc phụ thuộc. Hai file Word tại gốc là nguồn tham khảo; giữ nguyên trừ khi người dùng yêu cầu sửa.
- SRC-01 là yêu cầu môn học có thể cập nhật theo tuần. SRC-02 mô tả 30 bảng; tên file V1 nhưng nội dung ghi 2.0. Không tự đổi tên hoặc giả định đã duyệt.
- Dùng tiếng Việt rõ ràng trong tài liệu và trao đổi. Mã kỹ thuật có thể dùng tiếng Anh theo quy ước sẽ chốt khi triển khai.

## Phân biệt yêu cầu và đề xuất

- Ghi rõ điều nào từ nguồn, điều nào là đề xuất và điều nào cần xác nhận. Không chuyển suy luận từ tên bảng thành yêu cầu nghiệp vụ đã chốt.
- Người dùng đã chọn ngày 18/10/2026 làm đủ theo hai file: 7 phân hệ và mô hình 30 bảng. Demo hồ sơ thiết bị–sửa chữa chỉ là đợt đầu, không tự cắt các phân hệ còn lại khỏi sản phẩm cuối. Quy tắc nghiệp vụ chi tiết vẫn cần xác nhận.
- Nhóm đã xác nhận 3 người: một người báo cáo, người dùng backend, một người frontend; cả nhóm chưa biết code và dự định dùng AI hỗ trợ. Không hỏi lại số người hoặc tự gán tên/MSV/chữ ký/tỉ lệ đóng góp/năng lực review mã.
- Bản mềm Word nộp tối 19/10/2026 theo trả lời ngày 18/10; giờ và mẫu chưa có. Báo cáo quá trình tuần sau chưa có ngày cụ thể; demo chạy được là mục tiêu điểm cộng theo người dùng, chưa coi là bắt buộc từ giảng viên. Đọc `docs/08-ke-hoach-nop-bao-cao-va-demo.md` trước lập lịch gần hạn; lịch 9 tuần cũ chỉ còn tham chiếu.
- Backend đợt 1 dùng Spring Boot 3.5.16/Java 21/PostgreSQL/Spring JDBC/Flyway/JWT Bearer qua JSON. Đọc `docs/09-backend-dot-1.md` trước thay đổi auth/nghiệp vụ; các IMPL là mặc định triển khai dự thảo, chưa phải xác nhận từ giảng viên/bệnh viện. Người dùng đã yêu cầu frontend demo; lựa chọn triển khai React/TypeScript/Vite được ghi ở `docs/10-frontend-demo.md`. API Gateway vẫn hoãn, không tự coi đã được miễn yêu cầu nguồn.
- Không bịa số liệu khảo sát, NFR, coverage, test result hoặc commit history. Ghi TBD và mã Q khi thiếu thông tin; tiếp tục phần độc lập có thể làm.

## Tài liệu và truy vết

- Dùng Markdown UTF-8 cho tài liệu chuẩn bị. Giữ ID BR/UR/FR/NFR/US/UC/TC/T/D/Q đã có; không đổi ID chỉ để sắp lại thứ tự.
- Khi thay đổi phạm vi/quy tắc, cập nhật SRS, backlog, RTM, kế hoạch, kiến trúc/schema liên quan và sổ quyết định.
- Mỗi tính năng đã chọn cần Story có giá trị, tiêu chí Given–When–Then gồm quyền và ngoại lệ; mọi FR/NFR có đích kiểm chứng trong RTM.
- SRS_v1.0 hiện là dự thảo. Không ghi tài liệu đạt chuẩn, 3NF, checklist tuần 3 hoặc hệ thống nghiệm thu khi chưa có bằng chứng đầy đủ.
- Sơ đồ dùng để nộp cần cả nguồn và ảnh theo định dạng đã chốt. Sơ đồ chức năng/C1/C2 sơ bộ không thay ERD/DFD/UML.

## Khi được yêu cầu triển khai

- Phạm vi Q-03 đã chốt với người dùng là đủ theo nguồn; Gateway Q-04 được hoãn. Giữ các câu hỏi còn ảnh hưởng trực tiếp: quyền Q-05, FE Q-06, sửa chữa Q-07, auth Q-09, schema Q-10. Không yêu cầu người dùng duyệt lại quyết định đã xác nhận và không để Gateway hoãn chặn việc lập báo cáo độc lập.
- Kiểm tra phiên bản ổn định và tương thích theo tài liệu chính thức, khóa phiên bản khi tạo ứng dụng; không tự chọn preview hoặc cài thêm công cụ ngoài nhu cầu.
- Giữ backend chịu trách nhiệm quyền/phạm vi khoa và quy tắc chuyển trạng thái. Không dựa vào nút ẩn trên UI hoặc dữ liệu người dùng gửi để xác định người báo sự cố.
- PostgreSQL là DB mục tiêu của đề xuất: rà soát kiểu, FK/check/index, schema và transaction. Không sao chép AUTO_INCREMENT/DATETIME/BIT(1) từ MySQL nguyên trạng.
- Kiểm tra schema trên PostgreSQL; không coi test H2 là đủ. Không xóa cứng tài sản/lịch sử hoặc tự loại bảng đích FK mà không xử lý thiết kế.
- Không đưa secret hoặc dữ liệu thật nhạy cảm vào repo, frontend, seed hoặc log. Dùng cấu hình bên ngoài cho secret; response không trả password/password hash; token chỉ truyền theo hợp đồng auth, không ghi log.
- Không tự thêm phân hệ, chatbot/AI, mobile, Redis, RabbitMQ hoặc microservices khi chưa có căn cứ trong phạm vi đã chốt.

## Kiểm chứng và báo cáo kết quả

- Ở giai đoạn tài liệu: kiểm tra nguồn, tính nhất quán ID, trạng thái đề xuất và liên kết; không cần tạo test mã ứng dụng.
- Khi triển khai: chạy kiểm tra phù hợp với thay đổi và checklist môn học; ghi rõ đã chạy/chưa chạy, môi trường và kết quả. Chỉ ghi đạt khi có bằng chứng.
- Khi báo cáo, nêu file đã thay đổi, kết quả, hạn chế và việc cần tiếp tục. AI tạo nội dung không thay review độc lập của thành viên nhóm.

## Hiện trạng

Có hai nguồn Word, tài liệu, backend đợt 1, frontend demo, script Windows, migration 30 bảng và integration test trên PostgreSQL thật. Hướng dẫn ở `backend/README.md`, `frontend/README.md`; bằng chứng ở `docs/testing/`. Git đã khởi tạo và commit đầu ebd6a86 đã push main lên GitHub theo log người dùng. Đã tạo Neon và đang chuẩn bị đóng gói cho Render, chưa xác nhận ứng dụng online chạy được. Đọc `docs/11-trien-khai-render-neon.md` trước triển khai. Gateway, CI và các API/UI phân hệ còn lại chưa hoàn thành. Không coi migration có đủ bảng là phần mềm đã đủ phạm vi.

## Quy ước backend đợt đầu

- Token chỉ qua header/JSON, không qua cookie. Nếu chuyển sang cookie phải xử lý lại CSRF/CORS; không đổi nửa chừng mà bỏ cập nhật frontend/test.
- Giữ SQL có tham số và tên bảng server quyết định. Response không chứa password/password hash; secret/env/cache/log không được commit.
- Không sửa migration đã áp dụng trên DB cần giữ dữ liệu; thêm migration mới. Không dùng DB demo persistent cho các test cần reset dữ liệu.
- Chạy `scripts/test-backend.ps1` khi thay đổi nghiệp vụ/auth/schema. Test phải dùng PostgreSQL; không thay H2 để né khác biệt SQL.
- Thư mục `.tools`, `.runtime`, `.env.local`, `backend/target` bị Git bỏ qua. Không xóa dữ liệu local hoặc log bằng thao tác dọn dẹp ngoài yêu cầu.

## Quy ước frontend demo

- Đọc `frontend/README.md` và `docs/10-frontend-demo.md`. Giữ feature theo phân hệ; API client tập trung, kiểu dữ liệu và nhãn tiếng Việt dùng chung. Khóa phiên bản/giữ `pnpm-lock.yaml`; không tạo thêm lockfile npm/yarn.
- Không lưu token vào localStorage/sessionStorage hoặc log; refresh phải single-flight để không làm reuse token khi API chạy song song. Đăng xuất thu hồi server và xóa bộ nhớ; không tự chuyển sang cookie mà bỏ cập nhật CSRF.
- Form chọn ID từ API thật; giữ version khi sửa/hoàn tất và hiển thị lỗi 400/403/409. Không hardcode ID seed hoặc mật khẩu, không đưa file môi trường gốc vào frontend.
- Build bằng `scripts/build-frontend.ps1`, client test bằng `scripts/test-frontend.ps1`. E2E dùng Edge/API local và tạo hồ sơ `UI-E2E-*` trong DB demo; giữ lịch sử, không dùng DB thật. Không ghi kết quả chưa chạy.
- `frontend/node_modules`, `frontend/dist`, kết quả Playwright và secret local bị Git bỏ qua. Vite proxy không thay API Gateway. Không chạy thêm frontend/backend trùng cổng khi phiên cũ đang chạy.

## Quy ước triển khai demo online

- Dockerfile đóng gói frontend vào JAR qua profile Maven `bundle-web`; profile Spring `cloud` phục vụ chung một origin. Giữ local mặc định 127.0.0.1; chỉ cloud nghe 0.0.0.0 và cổng PORT.
- Chỉ GET các tệp giao diện được công khai; không nới `/api/**` thành permitAll. Swagger tắt ở cloud; health chỉ trả trạng thái.
- DB_URL chỉ chứa host/database và tham số SSL; mật khẩu Neon/khóa JWT chỉ trong Environment của Render, không truyền Docker build args hoặc đưa vào Git. File render-secrets.txt nằm trong .runtime bị bỏ qua.
- Không tự xóa/reset DB online. Seed demo chỉ với dữ liệu giả và DB mới; thay APP_DEMO_PASSWORD không đặt lại tài khoản đã seed. Kết nối trực tiếp cho Flyway/Neon trong đợt này.
- Chạy scripts/build-deployment.ps1 để build frontend, test-backend trên DB tách biệt và package JAR. Ghi rõ chưa build Docker/chưa kết nối Neon/chưa deploy nếu thiếu bằng chứng. E2E có thể dùng E2E_BASE_URL để kiểm tra JAR chung origin.
