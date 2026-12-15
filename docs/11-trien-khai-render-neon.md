# Đưa bản demo lên Render và Neon

## Bản năm vai trò

Bản chính truy cập qua [Gateway](https://ktpmud-demo-gateway.onrender.com/). Kho dự án dùng nhánh main cho bản Render. Flyway nâng cấp theo thứ tự V9, V10, V11 trên cơ sở dữ liệu đang có. Quyền quản trị và quyền quyết định mua sắm, thanh lý áp dụng theo [mô hình năm vai trò](15-phan-quyen-va-phe-duyet.md).

Trên dịch vụ backend của nhóm, OnlineHospitalDemo chạy ở profile cloud với hostname đã chỉ định. Biến APP_DEMO_PASSWORD phải có giá trị hợp lệ. Bộ nạp chỉ tạo director và manager2 nếu còn thiếu, không đặt lại mật khẩu tài khoản cũ. Dấu mốc HOSPITAL_SAMPLE_ADDED giữ bộ sáu khoa cũ. Dấu mốc PERFORMANCE_SAMPLE_ADDED ghi nhận lần bổ sung lịch sử mẫu riêng cho các máy BV26 đủ điều kiện.

Chi phí giả lập được tính theo ngày Việt Nam, không tạo phiếu mới hay thay trạng thái máy. Nhật ký sử dụng chỉ bổ sung cho ngày đã qua còn trống. Máy đã chuyển khoa, đang sửa hoặc chờ xử lý có thể làm số liệu khác bản local. Bộ nạp chạy trong giao dịch có khóa và tự bỏ qua khi đã có dấu mốc hoàn tất. Không xóa dữ liệu hay dấu mốc để chạy lại. Kiểm tra ứng dụng qua Gateway và đối chiếu mã bản ghi trước và sau triển khai.

## Hướng dẫn khởi tạo ban đầu

Cập nhật ngày 19/10/2026. GitHub đã có commit đầu `ebd6a86` trên nhánh `main`. Người dùng đã tạo Neon Free tại Singapore, nhánh `production`, DB `neondb` và lưu cấu hình Java. Chưa kết nối ứng dụng với Neon hoặc tạo bản Render chạy thật. Hướng dẫn này là các bước tiếp theo, không phải kết quả triển khai thành công.

## Bản đóng gói hoạt động thế nào

Dockerfile build React thành tệp tĩnh, sau đó Maven profile `bundle-web` đưa các tệp vào JAR Spring Boot. Render chỉ chạy Java; trình duyệt và `/api/v1` dùng chung một địa chỉ. Không cần Vite hoặc cổng 5173 trên Render, không cần mua tên miền. Dữ liệu lưu riêng tại Neon; không đưa DB local hoặc `.env.local` lên máy chủ.

Image Node 24.19.0, Maven 3.9.11 với Java 21 và Temurin JRE 21 được lấy từ thư viện Docker chính thức và khóa digest trong Dockerfile. Container chạy bằng UID không phải root. `.dockerignore` chỉ cho phép các đầu vào build cần thiết; báo cáo, tài liệu gốc, log, Git, dữ liệu và secret local không vào build context.

Profile `cloud` nghe `0.0.0.0`, ưu tiên cổng `PORT` của Render, mặc định 10000. Giao diện public chỉ gồm GET `/`, `/index.html`, `/favicon.svg`, `/assets/**`; API nghiệp vụ vẫn được bảo vệ. Swagger bị tắt ở profile này. Local vẫn dùng cấu hình và hướng dẫn hiện có.

## Bước 1 Đưa cấu hình triển khai lên GitHub

Mở PowerShell ở thư mục `ktpmud`, chạy lần lượt:

```powershell
git add Dockerfile .dockerignore .gitignore AGENTS.md README.md backend frontend/playwright.config.js scripts docs
git diff --cached --stat
git commit -m "Prepare Render deployment with bundled frontend"
git push
```

Lệnh chọn `docs` sẽ bao gồm báo cáo tiến độ Word mới ở `docs/reports`; chỉ đẩy lên repository Private của nhóm. Hai nguồn Word tại gốc và các ảnh gốc chưa được chọn bằng lệnh này. Không dùng `git add -f`, không tải `.env.local`, `.runtime` hoặc chuỗi kết nối lên GitHub. Nếu gặp lỗi commit/push, xử lý lỗi trước khi sang bước tạo dịch vụ.

## Bước 2 Tạo khóa và mật khẩu riêng cho online

Chạy:

```powershell
.\scripts\create-cloud-secrets.ps1
notepad .\.runtime\render-secrets.txt
```

File riêng có `JWT_SECRET` và `APP_DEMO_PASSWORD`, Git đã bỏ qua `.runtime`. Giữ Notepad để tự sao chép giá trị sang Render; không gửi nội dung vào chat, ảnh chụp hoặc báo cáo. Không cần sửa file `.env.local` dùng cho local. Script không ghi đè khi đã có file.

## Bước 3 Tạo Web Service trên Render

1. Trong Render Dashboard chọn **New → Web Service**. Không chọn Postgres hoặc Static Site.
2. Chọn repository **quangtfpearl/ktpmud_quan_ly_thiet_bi_y_te**. Nếu chưa thấy, dùng **Configure account** để cho Render quyền truy cập đúng repository này trên GitHub.
3. Điền **Name**: `ktpmud-demo` hoặc tên còn trống. **Region**: Singapore nếu có. **Branch**: `main`.
4. **Runtime/Language**: Docker. **Root Directory**: để trống. **Dockerfile Path**: `./Dockerfile`. Nếu có **Docker Build Context**: `.`. Không chọn root là `backend`, vì Docker cần cả frontend.
5. **Instance Type**: Free nếu tài khoản có lựa chọn này. Nếu chỉ thấy gói trả phí, kiểm tra lại các lựa chọn trước khi tạo. Không thêm disk hoặc database Render.
6. Trong **Advanced**, đặt **Health Check Path** là `/actuator/health`. Giữ **Docker Command** trống để dùng lệnh trong image. Không nhập Build Command hoặc Start Command kiểu Node/Maven.
7. Chưa bấm **Deploy Web Service** cho đến khi nhập đủ biến ở bước 4.

Tên, vị trí nút có thể thay đổi theo giao diện Render; chọn theo ý nghĩa trường. Không nhập secret vào Docker build arguments hoặc mã nguồn.

## Bước 4 Nhập Environment Variables

Trong phần **Environment Variables**, thêm từng key và value, không có dấu ngoặc kép bao ngoài:

| Key | Giá trị cần nhập |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `cloud` |
| `DB_URL` | `jdbc:postgresql://HOST_TRUC_TIEP_NEON:5432/neondb?sslmode=require&channelBinding=require` |
| `DB_USERNAME` | Role trên Neon, trong cấu hình người dùng đang là `neondb_owner` |
| `DB_PASSWORD` | Mật khẩu role Neon lấy từ hộp Connect |
| `JWT_SECRET` | Giá trị riêng trong `.runtime/render-secrets.txt` |
| `APP_DEMO_ENABLED` | `true` để khởi tạo dữ liệu demo trên DB mới |
| `APP_DEMO_PASSWORD` | Giá trị riêng trong `.runtime/render-secrets.txt`; mật khẩu này dùng cho bản online |

**Cách lấy DB_URL từ cấu hình Java Neon:** dùng host trực tiếp khi đã tắt **Connection pooling**, tên DB `neondb`, cổng 5432 và các tham số SSL như bảng. Không đưa phần `user=...` hoặc `password=...` vào `DB_URL`, vì đã có hai biến riêng. Giữ đúng chữ hoa/thường `channelBinding`. Không dùng `postgresql://` hoặc câu lệnh `psql`; JDBC cần tiền tố `jdbc:postgresql://`. Nếu Neon hiện đoạn Java `String connectionString = "...";`, chỉ lấy các giá trị cần thiết, không dán cả dòng mã.

`PORT` do Render cung cấp, không cần thêm. Không thêm `ALLOWED_ORIGINS` khi UI/API dùng chung một địa chỉ. Nếu không chắc cách tách thông tin, gửi ảnh tên trường đã che password và toàn bộ connection string; không gửi secret để nhờ sửa.

## Bước 5 Deploy và theo dõi log

1. Bấm **Deploy Web Service**. Render tải mã từ GitHub, build frontend rồi backend và khởi động Java.
2. Trong **Logs**, chờ build xong. Flyway sẽ tạo bảng nếu DB Neon mới. Không cần chạy SQL nguồn hoặc tạo bảng thủ công.
3. Chờ trạng thái **Live**. Mở địa chỉ Render cấp dạng `https://ten-dich-vu.onrender.com`.
4. Mở thêm `/actuator/health`; kết quả bình thường là `{"status":"UP"}`. Mở trang gốc để thấy giao diện, không cần Swagger.

Chỉ ghi đã triển khai thành công sau khi link hoạt động và kiểm tra nghiệp vụ. Khi gửi lỗi, chỉ gửi đoạn lỗi cần thiết; che chuỗi kết nối và thông tin bí mật. Không chia sẻ toàn bộ Environment.

## Bước 6 Đăng nhập và kiểm tra từ mạng ngoài

1. Dùng `admin`, `manager`, `staff`, `technician`; mật khẩu là `APP_DEMO_PASSWORD` online đã tạo ở bước 2, không mặc định giống local.
2. Đi hết luồng thiết bị → báo hỏng → kỹ thuật tiếp nhận → hoàn tất → lịch sử; kiểm tra staff chỉ thấy khoa được phân công.
3. Dùng điện thoại bật 4G/5G để mở link; kiểm tra khi frontend/backend local đã tắt.
4. Sau khi seed thành công, có thể đổi `APP_DEMO_ENABLED` thành `false` rồi redeploy để tắt khởi tạo demo ở các lần khởi động sau. Điều này không xóa tài khoản hoặc dữ liệu đã có.

DB online là DB mới, dữ liệu local không tự được sao chép. Seed chỉ chạy khi chưa có user. Đổi `APP_DEMO_PASSWORD` trong Environment sau lần seed **không đổi mật khẩu tài khoản hiện có**; không thử xóa DB để đặt lại mật khẩu. Bản này là demo dùng dữ liệu giả cho nhóm/giảng viên, chưa phải hệ thống vận hành bệnh viện.

## Cập nhật phiên bản về sau

Chỉnh sửa và kiểm tra local, sau đó commit/push. Khi **Auto Deploy** được bật trên nhánh `main`, Render tạo bản chạy mới. Giữ nguyên Web Service và Neon để giữ link/dữ liệu. Thay đổi schema bằng migration mới; sao lưu trước các thay đổi dữ liệu quan trọng. Không bật tự động dọn hoặc reset DB khi khởi động.

## Giới hạn và xử lý lỗi thường gặp

| Hiện tượng | Kiểm tra |
|---|---|
| Không tìm thấy Dockerfile | Đã push file mới, Root Directory trống, đường dẫn Dockerfile đúng |
| Không phát hiện port | Có profile `cloud`; không đặt `SERVER_ADDRESS=127.0.0.1` trên Render; không đổi `PORT` tùy ý |
| JDBC URL không hợp lệ | Tiền tố `jdbc:postgresql://`, không có dấu ngoặc kép hoặc mã Java bao quanh |
| Lỗi xác thực DB | `DB_USERNAME`/`DB_PASSWORD` của Neon, không phải mật khẩu local |
| Lỗi SSL hoặc không kết nối DB | Host trực tiếp chính xác, SSL parameters đúng; xem trạng thái Neon |
| Không đăng nhập được tài khoản demo | Kiểm tra lần seed đầu, `APP_DEMO_ENABLED`, mật khẩu online; đổi env không đặt lại password đã seed |
| Mở lần đầu chậm | Free Render có cơ chế ngủ khi không dùng; mở link và thử trước giờ báo cáo |

Neon và Render Free đều có hạn mức tài nguyên; không cam kết miễn phí vô hạn hoặc hiệu năng ổn định. Không tạo database Render thử 30 ngày trong phương án này. Cần kiểm tra version PostgreSQL thực tế của Neon và kết quả migration trước khi báo nghiệm thu; bản local đã kiểm chứng PostgreSQL 14.22 không tự bảo đảm mọi phiên bản cloud.

Nguồn chính thức đối chiếu: [Render Web Services và port](https://render.com/docs/web-services), [Docker on Render](https://render.com/docs/docker), [Health Checks](https://render.com/docs/health-checks), [Neon Java JDBC](https://neon.com/docs/guides/java). Kết quả kiểm tra bản đóng gói local ở [báo cáo kiểm thử triển khai](testing/deployment-local.md).
