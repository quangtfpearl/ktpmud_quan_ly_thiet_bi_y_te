# Giao diện demo đợt 1

Người dùng yêu cầu làm frontend cho luồng backend đã thử thành công. Đây là cho phép triển khai giao diện demo, không tự chuyển các quy tắc dự thảo thành nghiệp vụ đã được giảng viên/bệnh viện duyệt. Phạm vi sản phẩm cuối vẫn đủ theo hai nguồn; Gateway tiếp tục hoãn.

## Lựa chọn triển khai

**Bổ sung 19/10:** có Dockerfile và Maven profile `bundle-web` để phục vụ tệp build từ Spring Boot trên cùng origin. Vite proxy vẫn chỉ dùng local. Xem [triển khai Render và Neon](11-trien-khai-render-neon.md); bản cấu hình này chưa đồng nghĩa ứng dụng online đã chạy.

| Mã | Lựa chọn | Giới hạn |
|---|---|---|
| FE-01 | React 19.3.1, TypeScript 7.0.2, Vite 8.3.4; pnpm lockfile | Agent lựa chọn để thực hiện yêu cầu giao diện, không phải công nghệ do giảng viên chỉ định. Phiên bản lấy từ npm registry chính thức và đối chiếu tài liệu ngày triển khai |
| FE-02 | Tách `features/auth`, `overview`, `equipment`, `repair` và UI/HTTP dùng chung | Điều hướng hash cho ba trang, chưa thêm thư viện state/router/UI không cần thiết |
| FE-03 | JWT/refresh chỉ trong bộ nhớ; refresh single-flight và đổi token sau rotation | Tương thích IMPL-02–04. F5 cần đăng nhập lại; không dùng cookie hoặc lưu token trình duyệt lâu dài |
| FE-04 | Backend là nguồn quyền, phạm vi khoa, trạng thái và người báo | UI ẩn thao tác không có quyền chỉ để dễ dùng; không thay cơ chế kiểm tra server |
| FE-05 | Chạy frontend 127.0.0.1:5173, proxy `/api` sang 127.0.0.1:8080 | Chỉ local; không phải Gateway hoặc bản triển khai production |
| FE-06 | Bảng có tìm kiếm/lọc/phân trang, trạng thái tải/rỗng/lỗi và form tiếng Việt | Số liệu tổng quan lấy từ API theo quyền, không có biểu đồ/số liệu giả |
| FE-07 | Chỉ các trường hồ sơ thiết bị cần cho demo được đưa lên form | PUT giữ lại trường chưa cho sửa; mã/khoa cố định khi sửa. Chưa có UI dự án, điều chuyển hoặc tính khấu hao |

Tham khảo chính thức: [React versions](https://react.dev/versions), [Vite guide và yêu cầu Node.js](https://vite.dev/guide/), [npm registry React](https://registry.npmjs.org/react/19.3.1), [Vite](https://registry.npmjs.org/vite/8.3.4), [TypeScript](https://registry.npmjs.org/typescript/7.0.2). Dùng Node.js 24.19.0 đang có trong bộ runtime, đáp ứng yêu cầu engine của Vite; không cài Node toàn hệ thống.

## Màn hình và truy vết

| Màn hình | Yêu cầu/Story liên quan | API chính | Giới hạn |
|---|---|---|---|
| Đăng nhập/đăng xuất | FR-01, US-01, US-02; NFR-01/02 | auth/login, refresh, logout | Chưa có quên mật khẩu, SSO hay quản lý phiên |
| Tổng quan | Dữ liệu FR-06, FR-08–FR-11 được tổng hợp để hỗ trợ demo | equipments, repair-requests với size/status | Tiện ích trình bày, không tự thêm FR hoặc coi là báo cáo thống kê nghiệp vụ đã chốt |
| Thiết bị: danh sách, chi tiết, thêm/sửa | FR-05, FR-06, US-06, US-07 | equipments, departments, catalogs | Chưa có UI gán người phụ trách/điều chuyển; danh mục chỉ tra cứu qua form |
| Báo hỏng | FR-08, US-09 | POST repair-requests | Dùng equipmentId từ dòng thiết bị, người báo do server xác định |
| Phiếu: xem/tiếp nhận/hoàn tất | FR-09, FR-10, US-10, US-11 | repair-requests, accept, complete | Chỉ người tiếp nhận hoặc admin ghi kết quả; version tự lấy từ phiếu |
| Lịch sử thiết bị | FR-11, US-12 | equipments/{id}/history | Lịch sử sửa chữa; chưa có đầy đủ lịch sử mọi phân hệ đích |

## Mở rộng về sau

Nền bố cục/đăng nhập/client có thể dùng lại, các phân hệ thêm theo thư mục riêng. Cần ưu tiên hợp đồng API và quy tắc duyệt trước UI cho phân hệ mới. Khi schema thay đổi, thêm migration thay vì sửa V1/V2 đã áp dụng. Xem [hướng dẫn frontend](../frontend/README.md) và [bằng chứng kiểm thử](testing/frontend-dot-1.md).

Chưa hoàn thành quản trị tài khoản/khoa/danh mục trên UI, bảo hành/bảo trì/kiểm định, điều chuyển, mua sắm, kiểm kê, thanh lý và kho. Chưa có Git/CI/deploy/HTTPS hoặc xác nhận nghiệp vụ ngoài nhóm. Các câu hỏi Q-05/Q-07/Q-09/Q-10/Q-16 vẫn còn phần chưa chốt; giao diện sử dụng các IMPL hiện có.
