# Kiểm chứng bản đồ án 0.2

**Bằng chứng lịch sử:** bảng 32 test bên dưới là bản 0.2 trước lượt thêm Gateway. Có thay đổi tiếp theo về Gateway/CORS và JAR được build lại; xem [bằng chứng mới](gateway.md). SHA của bản 0.2 là snapshot của lượt trước, không cam kết trùng JAR mới cùng tên.

Ngày chạy: **01/11/2026**, Windows, Java 21, PostgreSQL 14.22, Edge headless. Đây là kết quả chạy thật trên máy local, không phải nghiệm thu nghiệp vụ bệnh viện hoặc kết quả GitHub Actions.

| Kiểm tra | Kết quả cuối |
|---|---|
| `scripts/build-frontend.ps1` | Đạt: TypeScript strict và Vite tạo dist |
| `scripts/test-frontend.ps1` | 5 ca đạt, không lỗi: refresh single-flight, logout, 403/validation và race với refresh |
| `scripts/build-deployment.ps1` | Đạt: frontend + 32 integration tests trên PostgreSQL riêng + package JAR |
| Backend | **32 tests, 0 failures, 0 errors, 0 skipped**, lượt cuối 44.436 giây |
| E2E trên JAR chung origin 8080 | **6 kịch bản đạt**, Edge headless, 20.5 giây |
| Khởi động DB demo local có dữ liệu cũ | V2→V3 được áp dụng thành công, không reset, giữ tài khoản/dữ liệu cũ |
| OpenAPI | Xuất lại từ ứng dụng đang chạy, `info.version=0.2.0` |
| GitHub Actions, Docker build và deploy bản mới | Chưa chạy trong phiên này |

Tên đủ 32 test, tổng số và SHA-256 của JAR/OpenAPI được lưu trong [kết quả máy đọc](0.2-results-2026-11-01.json). Báo cáo chi tiết Surefire nằm trong `backend/target/surefire-reports`; log riêng tại `.runtime/build-complete-final.log`, `.runtime/client-final.log`, `.runtime/e2e-bundled-final.log` bị Git bỏ qua. Bản JAR vẫn giữ tên artifact `qltbyt-backend-0.1.0-SNAPSHOT.jar` để tương thích các script/Dockerfile cũ; phiên nghiệp vụ và OpenAPI là 0.2.

## Các nhóm backend đã kiểm tra

- Giữ các ca auth/refresh/logout/phạm vi khoa, hồ sơ, sửa chữa, rollback, cạnh tranh và tài sản web của đợt 1.
- Bảo hành có ngày hợp lệ; kế hoạch và nhật ký bảo trì lấy người thực hiện từ tài khoản, chặn version cũ; kiểm định và danh sách đến hạn hoạt động; danh sách kỹ thuật ngoài khoa không trả dữ liệu.
- Điều chuyển có quyền, duyệt đổi khoa nguyên tử, từ chối duyệt lặp/version cũ và khi còn sửa chữa; sau đổi khoa staff mất quyền đọc thiết bị ngoài phạm vi.
- Mua sắm lấy người đề xuất từ phiên thay vì input, chặn staff duyệt và đề xuất ngoài khoa; thanh lý giữ tài sản, đổi trạng thái, lưu sự kiện, chặn sửa hồ sơ hoặc báo hỏng sau thanh lý.
- Kiểm kê không đóng khi còn thiếu dòng; ghi từng kết quả có version, chặn cập nhật cũ, không sửa khi đợt đã đóng.
- Nhập kho cùng key không tăng tồn hai lần; đổi nội dung cùng key hoặc số âm/hai đích nhận bị từ chối; hai cấp phát đồng thời 7 đơn vị khi chỉ có 10 cho kết quả một 201 và một 409, tồn còn 3, ledger khớp số dư.
- Danh mục có version; nhà cung cấp liên kết đúng nhóm; dự án/chủng loại/đơn vị/NCC gắn và đọc lại qua hồ sơ thiết bị; không chọn tên bảng tùy ý từ route.
- Không tạo chu kỳ khoa; kết thúc thời kỳ công tác giữ lịch sử và thay đổi phạm vi trên phiên còn hoạt động.
- Chỉ ADMIN thay vai trò/quyền, giữ quản trị viên cuối cùng; thay quyền có hiệu lực với access token đang dùng; phiên chỉ chủ tài khoản thu hồi; đổi mật khẩu giữ mật khẩu có khoảng trắng, kiểm tra mật khẩu cũ và thu hồi thiết bị khác.
- Tạo một schema V2 riêng, lưu user/role/tồn cũ rồi chạy V3: user được giữ, quyền mới được cấp đúng và ledger có bút toán mở đầu 5 đơn vị.

## Sáu kịch bản trình duyệt trên JAR

1. Thêm/sửa thiết bị → staff báo hỏng → technician tiếp nhận/hoàn tất → lịch sử và đăng xuất.
2. Đăng nhập sai, danh sách rỗng, lỗi backend/thử lại và giới hạn khoa của staff.
3. Tạo loại vật tư → nhập 10/cấp 3 → tồn 7; lập/ghi bảo trì, ghi kiểm định; kiểm kê từng thiết bị rồi đóng.
4. Tạo vai trò chỉ đọc và tài khoản mới qua UI; menu/tổng quan phù hợp quyền; cập nhật hồ sơ cá nhân.
5. Sửa hồ sơ thiết bị có NCC đã ngừng hoạt động vẫn giữ đúng FK nhà cung cấp cũ.
6. Lập/duyệt điều chuyển, xem phiên; staff không thấy menu kho/quản trị hoặc tab kiểm kê, chỉ lập mua sắm trong khoa và không có nút duyệt.

Các E2E mới chỉ chấp nhận localhost, lấy mật khẩu từ file local, tạo dữ liệu giả `UI-E2E-*` và giữ lịch sử. Token không được ghi log/trace/screenshot. Ảnh `.runtime/workspace-e2e-stock.png` đã xem để kiểm tra bố cục màn hình desktop.

## Giới hạn

- Chưa đo tải/p95, coverage hoặc thực hiện pentest; không quy đổi 32 test thành tỷ lệ bao phủ hoặc nghiệm thu toàn bộ Scenario trong backlog.
- Chưa kiểm chứng mọi nút/ngoại lệ trên mobile, Safari/Firefox hoặc bằng người dùng độc lập. Một số thao tác danh mục/quản trị được kiểm tra API, không có E2E riêng cho mọi trường.
- Cấu hình CI mới chỉ được soạn, chưa có run GitHub. Chưa build Docker tại máy này, chưa kết nối hoặc nâng schema Neon trong phiên 01/11.
- Các quy tắc [IMPL-13–22](../12-hoan-thien-nghiep-vu.md) cần nhóm review. Gateway vẫn hoãn; NFR định lượng và tài liệu môn học chưa tự được nghiệm thu từ việc test đạt.
- Bộ test PostgreSQL cần khởi động `initdb`; môi trường sandbox hạn chế tạo tiến trình đã chặn lượt đầu. Kết quả cuối chạy với quyền tạo PostgreSQL tạm trên cổng ngẫu nhiên, tách khỏi DB demo và online.

## Tổng quan mua sắm ngày 04/12/2026

Bộ kiểm thử backend chạy trên PostgreSQL 14.22 tạm với Flyway V8 đạt 40/40 ca. Ca procurementOverviewUsesPendingRequestsAndInventoryOfTheSameTypeAndWard kiểm tra quyền, tổng dự toán, lọc theo trạng thái thiết bị cùng loại tại khoa, số lượng đề xuất và kết quả sau khi duyệt. Giao diện build thành công, 5/5 kiểm thử client đạt. Kịch bản Edge “director reviews the ward demand chart and approves a purchase” đạt qua Gateway local 8081: lập phiếu có loại máy và số lượng, chọn khoa, thử bộ lọc, đăng nhập quản lý phê duyệt và kiểm tra khoa rời biểu đồ sau phiếu cuối cùng. Bản kiểm tra dùng dữ liệu demo trên máy.

## Biểu đồ hiện trạng thiết bị ngày 04/12/2026

Trên PostgreSQL 14.22 tạm, 41/41 ca backend đạt. Ca mới kiểm tra bốn trạng thái, khoa chỉ có máy đã thanh lý, quyền theo khoa và truy cập khi chưa đăng nhập. Frontend build thành công, 5/5 ca client đạt. Một ca Edge qua Gateway local 8081 đăng nhập bằng tài khoản quản lý, bấm khoa có một thiết bị thử, đối chiếu trạng thái đang sử dụng 100%, chọn loại máy rồi chuyển sang khoa khác. Kịch bản tạo một khoa và một máy có mã UI-E2E trong cơ sở dữ liệu demo local.

## Đợt 2 · V10

- Backend chạy với PostgreSQL tạm, 50/50 ca đạt. Các trường hợp mới và liên quan được đối chiếu trong [RTM](../RTM.md).
- Frontend build thành công, 5/5 ca client đạt. Edge chạy trên JAR tích hợp giao diện tại 127.0.0.1:8090 với PostgreSQL riêng tại cổng 54330. Lần đầu 13/14 ca đạt. Sau khi cho bài kiểm kê chờ hộp thoại nhập kết luận đóng, chạy lại trên cơ sở dữ liệu mới đạt 14/14 ca.
- Bản demo qua Gateway 8081 trả HTTP 200, backend 8080 báo UP. V10 áp dụng thành công, trước và sau đều có 6 khoa và 69 thiết bị. Kiểm tra dữ liệu biểu đồ, chi tiết máy, danh sách lô và phạm vi khoa của nhân viên trên bản demo bằng thao tác đọc. Dữ liệu nghiệp vụ của kịch bản Edge nằm ở cơ sở dữ liệu thử riêng.
- Kết quả chỉ áp dụng cho môi trường local.

## V11 · Năm vai trò

- PostgreSQL tạm và Spring Boot đạt 51/51 ca, gồm 50 ca tích hợp và một ca đơn vị. Có kiểm tra nâng cấp phiếu cũ, từ chối sai thẩm quyền, duyệt trước khi thẩm định, gửi phiên bản cũ, từ chối thiếu lý do và thời điểm cập nhật trạng thái thanh lý.
- Frontend biên dịch thành công và đạt 5/5 ca client. Edge đạt 16/16 kịch bản trên cơ sở dữ liệu tạm riêng. Phiếu mua qua hai cấp, thanh lý qua ba người và điều chuyển giữ bước nhận tại khoa.
- Qua Gateway local 8081, đăng nhập thành công cả sáu tài khoản thuộc năm vai trò. Sau V11 còn đủ 6 khoa, 69 máy, 4 phiếu mua sắm chờ thẩm định, 4.807 bản ghi giờ máy và 25 khoản sửa chữa trong 90 ngày. Không duyệt phiếu trên dữ liệu trình diễn.
