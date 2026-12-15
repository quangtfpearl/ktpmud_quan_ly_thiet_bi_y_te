# Giao diện demo Quản lý Thiết bị Y tế

Trang Tổng quan dùng vai trò và quyền trả về từ phiên đăng nhập. Quản trị xem tài khoản, quyền và nhật ký. Quản lý xem phiếu chờ thẩm định, Ban giám đốc xem phiếu chờ quyết định. Cả hai xem được biểu đồ theo khoa. Kỹ thuật viên xem các phiếu sửa chữa gần đây và số phiếu chờ tiếp nhận. Nhân viên xem thiết bị theo khoa có phân công còn hiệu lực. Nếu có nhiều khoa, nhân viên chọn một trong các khoa được máy chủ trả về. Tài khoản kiêm nhiệm ưu tiên giao diện quản lý, sau đó đến kỹ thuật. Các sổ nghiệp vụ trong menu vẫn dùng quyền riêng.

**Gateway:** frontend phát triển tại 5173 hiện proxy `/api` tới Gateway 8081, backend ở 8080. Mở thêm PowerShell và chạy `scripts/start-gateway.ps1` trước khi dùng Vite. Hoặc build bundle rồi mở http://127.0.0.1:8081/ để dùng UI/API chung qua Gateway. [Hướng dẫn](../gateway/README.md). Override `VITE_API_TARGET=http://127.0.0.1:8080` nếu chủ đích debug trực tiếp backend. Các ghi chú proxy 5173→8080 bên dưới là lịch sử.

**Bản 0.2, 01/11/2026:** ngoài demo thiết bị–sửa chữa, menu đã có danh mục, khoa/nhân sự, tài khoản/vai trò, bảo hành/bảo trì/kiểm định, điều chuyển/mua sắm/kiểm kê/thanh lý, kho và tài khoản cá nhân/phiên. Xem [nghiệp vụ, quyền và cách demo](../docs/12-hoan-thien-nghiep-vu.md), [bằng chứng](../docs/testing/nghiep-vu-0.2.md). `features/workspace/schema.ts` định nghĩa trường/bảng theo phân hệ, `Workspace.tsx` phục vụ danh sách/phân trang/form từ API thật. `equipment/Assignees.tsx` bổ sung phân công. Không đổi cơ chế token hoặc lockfile. Các giới hạn “chưa có UI” ở phần lịch sử đợt 1 bên dưới được thay bằng cập nhật này.

React 19.3.1 + TypeScript 7.0.2 + Vite 8.3.4. Phiên bản trực tiếp được khóa trong `package.json`, phụ thuộc gián tiếp trong `pnpm-lock.yaml`. Màn hình gọi API thật; không có số liệu tổng quan giả. Đây là giao diện đợt đầu, chưa đủ 7 phân hệ.

## Mở ngay trên máy hiện tại

Đã bổ sung [cấu hình đóng gói chung frontend/backend cho Render](../docs/11-trien-khai-render-neon.md). Bản online không chạy Vite; giao diện build được đưa vào JAR Spring Boot, gọi API cùng origin. Chưa xác nhận đã deploy cloud.

Truy cập [giao diện](http://127.0.0.1:5173). Nếu Codex đã bật nền thì không chạy thêm một bản trên cùng cổng.

Đăng nhập bằng `admin`, `director`, `manager`, `manager2`, `staff` hoặc `technician`. Mật khẩu là giá trị `APP_DEMO_PASSWORD` trong file `.env.local` tại gốc dự án, giống Swagger. Không gửi file môi trường/token cho người khác hoặc đưa vào báo cáo.

## Khởi động lại sau khi tắt máy

Mở PowerShell ở thư mục `ktpmud`:

1. Chạy cơ sở dữ liệu và backend nếu chưa chạy:

   ```powershell
   .\scripts\start-database.ps1
   .\scripts\start-backend.ps1
   ```

2. Giữ cửa sổ backend mở. Mở một cửa sổ PowerShell khác tại `ktpmud` rồi chạy:

   ```powershell
   .\scripts\start-frontend.ps1
   ```

3. Mở `http://127.0.0.1:5173`. Giữ cả hai cửa sổ mở; nhấn Ctrl+C trong cửa sổ tương ứng để dừng.

Nếu đã bật bằng script chạy nền, dùng `scripts/stop-frontend.ps1` hoặc `scripts/stop-backend.ps1` trước khi chuyển sang chạy trong cửa sổ. Backend cổng 8080 và frontend cổng 5173 phải cùng hoạt động. Không cần mở Swagger để dùng giao diện.

Nếu PowerShell chặn script, dùng `Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass` trong cửa sổ đó rồi chạy lại; thay đổi chỉ tồn tại trong cửa sổ hiện tại.

## Lần đầu trên máy khác

Chuẩn bị backend theo [hướng dẫn backend](../backend/README.md), sau đó chạy ở gốc dự án:

```powershell
.\scripts\setup-frontend-tools.ps1
.\scripts\start-frontend.ps1
```

Lần đầu cần Internet. Script dùng Node.js sẵn trong bộ runtime Codex nếu có; nếu không thì tải Node.js 24.19.0 portable từ nodejs.org, kiểm tra SHA-256 và đặt vào `.tools/node`. Không sửa PATH toàn hệ thống. Thư viện frontend nằm trong `frontend/node_modules`; không gửi kèm thư mục này trong báo cáo. Nhánh tải Node portable đã kiểm tra đường dẫn/checksum chính thức nhưng chưa chạy cài mới trọn vẹn trên máy khác.

## Kịch bản demo

1. `manager` hoặc `manager2`: vào **Thiết bị y tế**, tìm/lọc, xem chi tiết; có thể thêm/sửa hồ sơ. Danh mục/khoa chọn từ dữ liệu thật, không phải nhập ID.
2. Đăng xuất qua nút góc trên phải. Đăng nhập `staff`: chỉ thấy thiết bị khoa được phân công. Chọn **Báo hỏng**, mô tả sự cố và gửi.
3. Đăng xuất, đăng nhập `technician`: vào **Yêu cầu sửa chữa**, mở phiếu vừa tạo, chọn **Tiếp nhận sửa chữa**.
4. Nhập chi phí, nội dung thực hiện và kết quả, bấm **Hoàn tất sửa chữa**. Phục hồi chuyển qua nghiệm thu độc lập rồi chờ khoa nhận. Chưa phục hồi cho phép ghi ngày hẹn và tiếp tục trên cùng phiếu hoặc kết luận không thể sửa.
5. Vào thiết bị → **Chi tiết** để xem lịch sử đã lưu. **Tổng quan** tính số liệu theo phạm vi tài khoản qua API.

Token tự được đính kèm; không cần sao chép như Swagger. Access token hết hạn sẽ được làm mới một lần qua refresh rotation. Token chỉ nằm trong bộ nhớ, không lưu localStorage/sessionStorage; F5 hoặc đóng trang cần đăng nhập lại. Tải lại trang không tự thu hồi phiên trên server; muốn kết thúc phiên thì dùng **Đăng xuất**.

## Cấu trúc và mở rộng

```text
src/
  App.tsx                  Khung giao diện, điều hướng và người đang đăng nhập
  components/UI.tsx        Nút/biểu tượng, hộp thoại, phân trang, trạng thái, lỗi
  features/auth/           Đăng nhập
  features/overview/       Số liệu tổng quan theo quyền
  features/equipment/      Danh sách, hồ sơ, thêm/sửa, lịch sử
  features/repair/         Báo hỏng, danh sách phiếu, tiếp nhận/hoàn tất
  lib/client.js            HTTP, bearer, refresh dùng chung và thu hồi phiên
  lib/api.ts               Cổng gọi API và tham số truy vấn
  lib/types.ts             Hợp đồng dữ liệu frontend
  lib/format.ts            Nhãn tiếng Việt và định dạng tiền/thời gian
  styles.css               Giao diện và kích thước màn hình
```

Thêm phân hệ mới bằng thư mục `features/<module>`, kiểu dữ liệu/API tương ứng và mục điều hướng trong `App.tsx`. Với danh sách có nhiều dữ liệu, giữ phân trang ở server. Các màn hình chọn hành động dựa trên permissions; backend vẫn kiểm tra quyền, khoa và quy tắc trạng thái mỗi request. Không sao chép logic nghiệp vụ vào giao diện để thay backend.

Khả năng mở rộng ở đây là thêm dần mà giữ nền đăng nhập, bố cục và API client; không có nghĩa mọi chức năng mới chỉ cần thêm một nút. Điều chuyển, kho, kiểm kê và quy trình duyệt còn cần chốt nghiệp vụ, bổ sung schema/API và kiểm thử. Đợt này chưa có UI quản lý tài khoản, khoa, danh mục, người phụ trách thiết bị hoặc các phân hệ còn lại.

## Build và kiểm thử

Ở gốc dự án:

```powershell
.\scripts\build-frontend.ps1
.\scripts\test-frontend.ps1
```

Build kiểm tra TypeScript rồi tạo `frontend/dist`. Kiểm thử client không cần backend. Kết quả thực tế và giới hạn ở [báo cáo frontend](../docs/testing/frontend-dot-1.md).

Kiểm thử trình duyệt cần backend + frontend đang chạy, dữ liệu demo và Microsoft Edge:

```powershell
. .\scripts\frontend-environment.ps1
Invoke-FrontendTask 'test:e2e'
```

E2E tạo thiết bị `UI-E2E-<thời gian>` và lịch sử sửa chữa trong DB demo local, giữ lại làm bằng chứng; không xóa tài sản/lịch sử. Chỉ chạy trên DB demo, không dùng dữ liệu thật. Trên máy này đã kiểm thử với Edge, chưa kiểm thử trên Firefox/Safari hoặc thiết bị di động thật.

Proxy `/api` trong Vite chỉ phục vụ phát triển/preview local; không thay API Gateway yêu cầu môn học. Khi triển khai thật cần máy chủ phục vụ `dist`, định tuyến `/api`, HTTPS và cấu hình phù hợp; chưa có bản deploy trong đợt này.

## Thử đợt 2 trên local

Tại **Thiết bị y tế → Chi tiết**, dùng tài khoản quản lý khác người tạo để nghiệm thu máy mới, sau đó dùng nhân viên đúng khoa để nhận. Với máy đang sử dụng, mở **Nhật ký sử dụng**. Xem giờ đã ghi ngay tại đó. Tại **Tổng quan → Chi phí sửa chữa**, quản lý chọn kỳ báo cáo và khoa để xem chi phí từng máy. [Quy trình kho và kiểm kê](../docs/14-quy-trinh-ban-giao-va-khac-phuc.md).

Từ V11, xem [hướng dẫn năm vai trò và phê duyệt](../docs/15-phan-quyen-va-phe-duyet.md).
