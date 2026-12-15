# Backend đợt 1 và quyết định triển khai

Ngày 18/10/2026, người dùng yêu cầu “hãy bắt đầu code back-end”. Phạm vi công việc đã chuyển từ chỉ tài liệu sang triển khai backend; không cần xin lại vì quy ước giai đoạn tài liệu cũ. Phạm vi sản phẩm cuối vẫn đủ theo hai nguồn, Gateway vẫn hoãn.

## Sản phẩm đã tạo

- [Backend và hướng dẫn chạy](../backend/README.md): Spring Boot 3.5.16, Java 21, Spring Security, JDBC, PostgreSQL, Flyway và springdoc 2.8.17.
- Migration V1 cho toàn bộ 30 bảng nguồn, chuyển kiểu sang PostgreSQL. V2 bổ sung ràng buộc cho đợt đầu; không có bảng nghiệp vụ bị tự loại.
- API tài khoản/phiên, khoa và nhân sự cơ bản, tra cứu danh mục, thêm/sửa/tìm thiết bị, gán người phụ trách, báo sự cố, tiếp nhận/hoàn tất sửa chữa và lịch sử.
- Script Windows chuẩn bị Java/Maven portable, PostgreSQL local có mật khẩu, chạy backend và test. Dữ liệu persistent local và DB kiểm thử được tách riêng.
- Bộ integration test trên PostgreSQL thật. Kết quả chạy phải đọc ở [báo cáo kiểm thử](testing/backend-dot-1.md), không suy ra từ việc có file test.

## Các lựa chọn kỹ thuật đợt đầu

Đây là lựa chọn triển khai để có bản chạy thử theo yêu cầu người dùng, **không phải xác nhận quy tắc vận hành từ bệnh viện hoặc giảng viên**. Khi sửa quy tắc, cập nhật test/spec và thêm migration nếu schema đã được dùng; không sửa migration cũ trên DB đã có dữ liệu.

| Mã | Lựa chọn đang áp dụng | Căn cứ/giới hạn |
|---|---|---|
| IMPL-01 | Backend một ứng dụng, PostgreSQL, Spring JDBC/Flyway | Giữ SQL sát nguồn; không tạo JPA/entity hoặc microservices lúc này |
| IMPL-02 | JWT HS256 15 phút, opaque refresh 7 ngày; chỉ lưu hash refresh | Theo nền tảng token trong SRC-02; secret ngẫu nhiên qua môi trường, không hardcode |
| IMPL-03 | Token qua Authorization/JSON, không qua cookie; FE giữ trong bộ nhớ | Thay cho đề xuất cookie chưa chốt trước đây; không có ambient cookie/session nên tắt CSRF cho API này. Nếu chuyển cookie phải thiết kế CSRF lại |
| IMPL-04 | Refresh rotation, phát hiện reuse, thu hồi phiên khi logout/khóa | Kiểm tra trạng thái tài khoản/thiết bị và quyền từ DB mỗi request; token cũ mất quyền khi phiên bị thu hồi |
| IMPL-05 | ADMIN quản trị, DIRECTOR quyết định mua sắm và thanh lý từ V11, EQUIPMENT_MANAGER quản lý thiết bị/khoa; DEPARTMENT_STAFF theo khoa; TECHNICIAN xử lý kỹ thuật và đọc toàn viện | Theo ma trận dự thảo; quyền tổ chức thực tế Q-05 vẫn cần nhóm rà soát. Bộ tên này là tên kỹ thuật, không tự đồng nhất chức danh ngoài đời |
| IMPL-06 | Một yêu cầu mở trên mỗi thiết bị; một phiếu sửa chữa trên mỗi yêu cầu ở đợt đầu | Giảm mơ hồ Q-07; muốn nhiều sự cố/lần sửa phải chỉnh quy trình và migration phù hợp |
| IMPL-07 | Báo hỏng chuyển HONG, tiếp nhận chuyển BAO_TRI; hoàn tất PHUC_HOI chuyển DANG_SU_DUNG, CHUA_PHUC_HOI giữ HONG | Quy tắc demo đề xuất; đóng yêu cầu không tự đồng nghĩa máy đã tốt |
| IMPL-08 | Người tiếp nhận là người ghi kết quả. Từ V11, ADMIN không xử lý thay | Lưu performed_by_user_id, kiểm tra quyền backend; chưa có lịch phân công kỹ thuật viên đầy đủ |
| IMPL-09 | Không đổi code hoặc department qua PUT hồ sơ; có version để phát hiện cập nhật cũ | Bảo toàn mã/lịch sử; API điều chuyển chưa triển khai |
| IMPL-10 | Dữ liệu ngoài khoa trả 404; thiếu quyền thao tác trả 403 | Giữ list/detail/history nhất quán; không dựa vào UI ẩn nút |
| IMPL-11 | Trạng thái thiết bị hỗ trợ CHUA_SU_DUNG, DANG_SU_DUNG, HONG, BAO_TRI, DA_THANH_LY | Hai trạng thái bổ sung là thiết kế đích; chưa có API thanh lý/điều chuyển/bảo dưỡng đầy đủ |
| IMPL-12 | Tomcat NIO2 và Apache HTTP client cho test | Xử lý lỗi selector loopback trên máy Windows hiện tại; không đổi cấu hình mạng toàn máy |

Tài liệu tham khảo kỹ thuật đã đối chiếu khi xây dựng: [Spring Boot 3.5 requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html), [Spring Security JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html), [springdoc](https://springdoc.org/), [Tomcat HTTP Connector](https://tomcat.apache.org/tomcat-10.1-doc/config/http.html). Phiên bản thư viện được khai báo trong POM, không dùng snapshot/preview.

## Thay đổi dữ liệu so với nguồn

V1 giữ 30 bảng/cột nguồn, chuyển identity/boolean/timestamptz. V2 bổ sung: unique username/email không phân biệt hoa thường; FK token thay thế; thời kỳ khoa có ID và khóa duy nhất theo ngày; version/timestamps thiết bị; check tiền/ngày/trạng thái; kết quả/người sửa; ràng buộc phiếu cùng thiết bị với yêu cầu và một phiếu/yêu cầu; một số index cho truy vấn lõi. Xem [migrations](../backend/src/main/resources/db/migration/V2__core_invariants.sql).

Chưa có bảo đảm chống mọi chu kỳ cơ cấu khoa hoặc chồng lấn thời kỳ khi sửa trực tiếp DB; API đợt đầu chưa cung cấp cấu trúc nhiều tầng. Kiểm kê chi tiết và ledger nhập/xuất tồn chưa được thêm vào migration vì chưa triển khai các luồng tương ứng; các vấn đề D vẫn phải theo dõi.

## Trạng thái và truy vết

US-01–US-12/FR-01–FR-11 có phần triển khai đầu tiên, chưa tự đánh dấu toàn Story hoàn tất hoặc mọi TC đạt. Một số chức năng được giới hạn rõ: user list tối đa 100 dòng; danh mục mới tra cứu; phân công thiết bị chưa ép cùng khoa/một người chính; xác thực chưa có SSO, quên mật khẩu hoặc UI quản lý phiên.

US-13–US-29 vẫn thuộc kế hoạch đầy đủ, chưa có API nghiệp vụ hoàn chỉnh. Có schema của một bảng không có nghĩa đã hoàn thành Story tương ứng. Lượt triển khai backend chưa tạo frontend hay báo cáo Word; ở lượt sau đã có [giao diện demo](10-frontend-demo.md), còn Word chưa được tạo.

## Việc người dùng làm tiếp

1. Mở Swagger UI theo hướng dẫn backend và đăng nhập bằng tài khoản demo từ `.env.local` của máy mình.
2. Thử một hồ sơ thiết bị, báo hỏng và sửa chữa; đọc lại dữ liệu sau tải trang.
3. Giao cho thành viên frontend tài liệu API đã xuất và quy tắc Bearer JSON, không gửi secret/JWT hoặc file môi trường.
4. Người báo cáo chỉ ghi chức năng có bằng chứng đã chạy; dùng test report cho phần chất lượng và ghi rõ các phân hệ còn lại chưa triển khai.
