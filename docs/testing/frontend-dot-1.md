# Kiểm thử frontend demo đợt 1

Thực hiện ngày 18/10/2026, Windows, Node.js 24.19.0, pnpm 11.25.0, React 19.3.1/TypeScript 7.0.2/Vite 8.3.4. E2E dùng Microsoft Edge headless qua Playwright 1.64.1, frontend `127.0.0.1:5173`, backend Spring Boot `127.0.0.1:8080`, DB demo PostgreSQL 14.22 hiện có. Không dùng API mock cho luồng nghiệp vụ; chỉ mô phỏng lỗi HTTP 503 trong ca giao diện xử lý lỗi.

## Kết quả đã chạy

| Kiểm tra | Kết quả | Bằng chứng |
|---|---|---|
| TypeScript + Vite production build | Đạt; 28 module được xử lý | `scripts/build-frontend.ps1`; `.runtime/frontend-build.log` |
| HTTP/auth client | 5 test đạt, 0 lỗi | `frontend/tests/client.test.mjs`; `.runtime/frontend-client-test.log` |
| Trình duyệt/API | 2 test đạt, 0 lỗi; lần chạy cuối 13,8 giây | `frontend/tests/e2e/demo.spec.js`; `.runtime/frontend-e2e-test.log`; `frontend/test-results/.last-run.json` |
| Xem ảnh desktop/mobile | Đã xem ảnh đăng nhập, tổng quan desktop 1366px và tổng quan mobile 390px; không tràn ngang toàn trang ở tổng quan mobile | `.runtime/frontend-login.png`, `.runtime/frontend-overview.png`, `.runtime/frontend-mobile.png`; test kiểm tra scrollWidth |

Log/ảnh runtime bị Git bỏ qua; mã nguồn test và hướng dẫn chạy được lưu trong dự án. Chưa có CI để lặp lại tự động trên máy khác.

## Nội dung kiểm chứng

Client test kiểm tra: nhiều API cùng 401 chỉ refresh một lần; refresh thất bại kết thúc phiên; 403 không lặp thao tác ghi; logout vẫn xóa phiên cục bộ khi mất mạng; refresh trả về muộn không khôi phục phiên đã đăng xuất. Không dùng secret thật trong unit test.

E2E thứ nhất kiểm tra: admin thêm thiết bị với khoa/loại lấy từ API, sửa model và tìm lại; staff không có nút thêm thiết bị, báo hỏng thành công và yêu cầu mở trùng bị báo lỗi; staff không có nút tiếp nhận; technician tiếp nhận, hoàn tất, thiết bị hoạt động lại và có lịch sử; manager truy cập được; localStorage/sessionStorage rỗng; F5 trở về đăng nhập; không có lỗi JavaScript được phát hiện trong kịch bản; chụp ảnh tổng quan/danh sách/mobile.

E2E thứ hai kiểm tra: thông báo sai mật khẩu; staff thấy `EQ-DEMO-A` và không thấy `EQ-DEMO-B`; tìm kiếm không có kết quả hiển thị trạng thái rỗng; lỗi 503 có thông báo và tải lại phục hồi danh sách; đăng xuất về màn hình đăng nhập.

E2E tạo hồ sơ `UI-E2E-<thời gian>` và phiếu sửa chữa trong **DB demo persistent**, giữ lại lịch sử để đối chiếu. Chạy lại sinh hồ sơ mới; không dùng test này trên DB vận hành/thật. Không ghi mật khẩu/token vào ảnh hoặc trace; trace và screenshot-on-failure tự động được tắt. Ảnh chụp sau đăng nhập không có token/mật khẩu.

## Giới hạn

- Không sửa backend/schema/OpenAPI trong lượt này, không chạy lại 17 backend integration tests; kết quả backend đã có ở [báo cáo riêng](backend-dot-1.md). E2E frontend bổ sung kiểm chứng tích hợp, không thay toàn bộ test backend.
- Hai E2E là hai kịch bản có nhiều assertion, không phải bao phủ toàn bộ TC/Gherkin trong kế hoạch. Không đo coverage, tải, p95 hay kết luận đạt toàn bộ NFR.
- Chưa kiểm thử Firefox/Safari, thiết bị di động thật, công cụ hỗ trợ đọc màn hình hoặc audit accessibility đầy đủ. Native dialog/label/focus-visible có trong UI nhưng không tự được coi là chứng nhận accessibility.
- Chưa có kiểm thử deploy production, HTTPS, quên mật khẩu, SSO, quản lý phiên trên UI hay các phân hệ chưa làm.
- Nhánh script dùng runtime Codex đã chạy; nhánh tải Node portable trên máy sạch chưa kiểm thử trọn vẹn. Đường dẫn tải Node.js/checksum chính thức đã được tra thành công.
- Người dùng đã báo thử các bước Swagger thành công trong trao đổi; thông tin này được ghi là phản hồi người dùng, không quy đổi thành các kết quả tự động ở bảng trên.
