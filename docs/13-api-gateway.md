# API Gateway — bổ sung theo SRC-01

Ngày 01/11/2026, người dùng đã yêu cầu triển khai Gateway sau khi đối chiếu file yêu cầu gốc. Quyết định hoãn trước đây được thay thế cho **phần Gateway**. Q-04 vẫn còn phần đối chiếu các thành phần khác và tiêu chí nghiệm thu giảng viên; không tự thêm mobile/cache/broker hoặc chuyển toàn hệ thống sang microservices.

SRC-01, Sprint 1 tuần 2–3, mục 3.4 yêu cầu OpenAPI và khung Gateway/routing cơ bản/mock để frontend làm song song. Hiện đã thêm module `gateway/` với routing thật tới backend và mock riêng. [Hướng dẫn Gateway](../gateway/README.md) mô tả phiên bản, khởi động, trách nhiệm và phương án deploy. [OpenAPI backend](api/openapi.yaml) và [hợp đồng lệnh](api/contracts-0.2.md) vẫn là hợp đồng nghiệp vụ được chuyển tiếp, chỉ đổi origin sang Gateway; không thêm nghiệp vụ tài sản.

```mermaid
flowchart LR
    U["Trình duyệt / React"] -->|"HTTP local :8081"| G["Spring Cloud Gateway MVC"]
    G -->|"HTTP nội bộ :8080, Bearer"| B["Spring Boot: 7 phân hệ"]
    B -->|"JDBC"| D[("PostgreSQL")]
    F["Vite :5173 khi phát triển"] -->|"proxy /api"| G
```

Đây là sơ đồ cấu trúc cập nhật, không thay toàn bộ C4/DFD/UML cần nộp. Trên cloud, HTTP giữa các container hoặc HTTPS tới URL backend phụ thuộc môi trường; chưa triển khai Gateway online trong lượt này.

## Quyết định thực thi

| Mã | Nội dung |
|---|---|
| IMPL-23 | Gateway MVC là ứng dụng riêng, default local 127.0.0.1:8081; backend 8080 và DB giữ nguyên. UI và API có thể cùng đi qua Gateway |
| IMPL-24 | Chuyển Authorization/path/query/body tới backend; backend vẫn kiểm tra JWT, thu hồi phiên, quyền/khoa và transaction. Gateway không có DB hoặc JWT secret |
| IMPL-25 | Chỉ proxy API `/api/v1/**` và GET các tệp giao diện được chỉ định; không proxy Swagger, tệp riêng hoặc actuator quản trị; health là của Gateway |
| IMPL-26 | Loại cookie và header Forwarded do client gửi; HTTP client không chia sẻ cookie, không tự theo redirect, không cấu hình retry. Lỗi kết nối trả 502 an toàn, lỗi backend giữ nguyên |
| IMPL-27 | Profile mock cung cấp GET `/mock/equipments`, có đánh dấu, không DB. Mock vắng mặt mặc định; cloud+mock bị chặn. Không thay API thật bằng mock |
| IMPL-28 | Backend bổ sung hai origin local 8081 cụ thể; không mở CORS mọi origin. Cloud phải cấu hình origin Gateway được dùng thực tế. Backend public vẫn cần kiểm tra JWT; hạn chế mạng là bước triển khai riêng |

Tương thích Spring Boot 3.5.x / Cloud 2025.0.x được đối chiếu [ma trận chính thức](https://github.com/spring-cloud/spring-cloud-release/wiki/Supported-Versions). Đã khóa BOM 2025.0.3 / Gateway 4.3.5 với Boot 3.5.16; mốc hỗ trợ OSS trong [release note](https://spring.io/blog/2026/06/11/spring-cloud-2025-0-3-aka-northfields-has-been-released/) không được hiểu là cam kết hỗ trợ sản xuất lâu dài. Dùng Apache HTTP client và Tomcat NIO2 tương thích Windows hiện tại, giữ hướng HTTP/JDBC/Bearer hiện có.

## Truy vết

US-GW-01: Là người phát triển frontend, tôi muốn một điểm vào ổn định với routing thật và fixture mock có đánh dấu để phát triển/kiểm thử song song mà không đổi hợp đồng nghiệp vụ.

```gherkin
Scenario: TC-GW-01 Chuyển tiếp yêu cầu hợp lệ
  Given backend đang chạy và người gọi có Bearer token đúng quyền
  When gửi yêu cầu qua Gateway với path, query và JSON hợp lệ
  Then backend nhận đúng nội dung và quyết định quyền/nghiệp vụ
  And mã trạng thái, response được trả về cho frontend

Scenario: TC-GW-02 Không nới quyền hoặc đường dẫn
  Given người gọi thiếu quyền hoặc yêu cầu một đường dẫn riêng không được proxy
  When gọi qua Gateway
  Then lỗi 401/403/404 của backend được giữ nguyên hoặc Gateway từ chối đường dẫn
  And không sửa dữ liệu ngoài quyền

Scenario: TC-GW-03 Backend không sẵn sàng
  Given backend không nhận kết nối
  When người dùng gọi API qua Gateway
  Then trả 502 có thông báo chung
  And không trả stack trace hoặc tự retry ghi dữ liệu

Scenario: TC-GW-04 Dữ liệu giả tách khỏi bản thật
  Given Gateway bật mock ở môi trường local
  When frontend đọc /mock/equipments
  Then có fixture mock được đánh dấu và không dùng DB
  And endpoint này không tồn tại ở profile thường hoặc cloud
```

Các ID yêu cầu nghiệp vụ cũ không đổi. COURSE-10, T01-10, NFR-01/02/06 có thêm bằng chứng ở [kiểm chứng Gateway](testing/gateway.md); khung mã và kiểm thử không tự đồng nghĩa giảng viên đã nghiệm thu.
