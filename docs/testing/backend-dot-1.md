# Kết quả kiểm thử backend đợt 1

Ngày chạy: 18/10/2026. Phiên bản: `qltbyt-backend 0.1.0-SNAPSHOT`, Spring Boot 3.5.16, Java 21.0.12.1, PostgreSQL **14.22** binary của embedded-postgres 2.2.2 trên Windows. Đây là PostgreSQL thật với JDBC/TCP; không dùng H2 hoặc mock database. Bản DB kiểm thử có cổng ngẫu nhiên, tách khỏi DB demo persistent local.

## Kết quả cuối

**17 integration tests: 17 đạt, 0 lỗi, 0 thất bại, 0 bỏ qua. Maven BUILD SUCCESS.** Bộ test mất 49,07 giây; toàn lệnh Maven mất khoảng 1 phút 6 giây trong lần chạy này. Đây là số đo của lần chạy cụ thể, không phải cam kết hiệu năng ứng dụng.

Sau test đã đóng gói JAR thành công, chạy bản local với PostgreSQL persistent trên cổng 54329 và backend cổng 8080. Smoke test bản đang chạy: health UP; login/read equipments/logout thành công; OpenAPI 3.0.1 với 18 path được xuất vào [openapi.yaml](../api/openapi.yaml). Seed local có 2 hồ sơ thiết bị demo. Smoke test không để lại token đăng nhập đang dùng từ thao tác kiểm tra.

Bằng chứng sinh bởi công cụ sau khi chạy: `backend/target/surefire-reports/TEST-vn.edu.qltbyt.BackendIntegrationTest.xml` và file `.txt` cùng bộ. Các file `target` không commit; chạy lại `scripts/test-backend.ps1` để tái tạo. Mã kiểm thử: [BackendIntegrationTest.java](../../backend/src/test/java/vn/edu/qltbyt/BackendIntegrationTest.java).

| Ca integration | Nội dung kiểm tra | Kết quả |
|---|---|---|
| migratesAllSourceTablesOnRealPostgres | DB là PostgreSQL; 30 bảng nguồn + bảng lịch sử Flyway; 2 migrations thành công | Đạt |
| validatesAuthenticationWithoutExposingCredentials | Thiếu/sai token, sai mật khẩu, profile không trả password/hash | Đạt |
| enforcesDepartmentScopeOnListsDetailsAndHistory | Nhân viên không xem/list/history/báo sự cố khoa khác; không được tạo thiết bị | Đạt |
| createsPersistsAndValidatesEquipment | Tạo/lưu DB, trùng mã, tiền âm, FK không tồn tại, size không hợp lệ | Đạt |
| rejectsStaleEquipmentUpdatesAndDirectDepartmentChange | Version cũ bị từ chối; không đổi khoa trực tiếp qua hồ sơ | Đạt |
| completesRepairWorkflowWithCorrectActorStateAndHistory | Người báo từ phiên, chống yêu cầu trùng, kiểm tra quyền tiếp nhận, ngày kết thúc, hoàn tất và lịch sử | Đạt |
| unsuccessfulRepairDoesNotMarkEquipmentAsWorking | Đóng lần sửa không phục hồi vẫn giữ thiết bị HONG | Đạt |
| acceptsOnlyOnceUnderConcurrentRequests | Hai HTTP request cùng tiếp nhận, chỉ một thành công và có một phiếu | Đạt |
| rollsBackRequestWhenEquipmentUpdateFails | Gây lỗi thật ở bước cập nhật thiết bị, yêu cầu được rollback | Đạt |
| refreshRotationAndReuseRevokeTheSession | Làm mới tạo cặp mới; dùng lại refresh cũ thu hồi phiên | Đạt |
| logoutImmediatelyInvalidatesAccessAndRefresh | Logout từ chối cả access token và refresh token cũ | Đạt |
| adminCanCreateAndLockAccountWithoutLeakingHash | Tạo tài khoản an toàn, khóa vô hiệu phiên/đăng nhập | Đạt |
| databaseRejectsRepairLinkedToWrongEquipment | FK PostgreSQL từ chối phiếu và yêu cầu khác thiết bị | Đạt |
| validatesDepartmentMembershipAssignmentsAndCatalogAccess | Tạo khoa, phân công, chống trùng, tra danh mục và phân công thiết bị | Đạt |
| exposesOpenApiAndHealth | Health, OpenAPI JSON/YAML, Swagger UI truy cập được | Đạt |
| searchesLiteralTextAndPreventsQueryInjection | Tìm theo mã đúng, chuỗi thử SQL injection được xử lý là dữ liệu | Đạt |
| concurrentRefreshSerializesRotationWithoutDeadlock | Hai refresh cạnh tranh trả 200/401 theo cơ chế rotation/reuse, không deadlock | Đạt |

## Phạm vi và giới hạn

17 test Java không tương đương 17 Story, cũng không tự tương đương việc mọi TC-01–TC-58 trong RTM đã đạt. Một test có nhiều kiểm tra; các chức năng chưa triển khai chưa được kiểm thử. Không tuyên bố coverage mã nguồn hoặc độ phủ yêu cầu 100%; chưa đo line/branch coverage.

Chưa kiểm thử frontend/E2E trình duyệt, tải, uptime, triển khai production, các bản PostgreSQL khác, mọi kiểu dữ liệu lỗi hoặc các phân hệ còn lại. Native PostgreSQL 14.22 là bản đã thực sự kiểm chứng ở lượt này; khi nâng DB phải thử lại migration và test, không suy ra đã chạy trên PostgreSQL 17/18.

Các cấu hình/rule đang dùng ở [quyết định triển khai](../09-backend-dot-1.md) là mặc định demo, chưa thay cho xác nhận nghiệp vụ thực tế. Seed chỉ là dữ liệu mẫu, không phải khảo sát bệnh viện.

## Lỗi đã phát hiện và sửa trong quá trình xây dựng

- JDK HTTP client và Tomcat NIO gặp lỗi selector loopback trên host Windows; dùng Apache HTTP client cho test và connector NIO2 cho server. Không chỉnh Winsock/firewall toàn máy.
- Bản OpenAPI YAML ban đầu bị bảo vệ bởi matcher chưa bao quát `.yaml`; đã sửa matcher và test cả JSON/YAML/Swagger UI.
- Các lỗi duplicate/check/FK có chủ đích xuất hiện trong log PostgreSQL khi thử ca sai; đó là đầu vào kiểm thử và API đã trả lỗi dự kiến, không coi các dòng ERROR đó tự động là một test thất bại.

Ngày/giờ và kết quả trong XML/Surefire là bằng chứng gốc. Nếu sửa mã hoặc migration sau lần chạy này, cần chạy lại kiểm tra phù hợp và cập nhật báo cáo.
