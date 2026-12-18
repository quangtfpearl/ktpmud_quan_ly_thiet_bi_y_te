# Kiến trúc đề xuất và lựa chọn giao diện

Giao diện dùng chung EntitySelect để tìm thiết bị và nhân sự qua API có phân quyền. Backend đã gỡ các tuyến nghiệp vụ tài sản, giữ nguyên bảng lịch sử. StockService xác thực khoa nhận trước khi khóa tồn và phân bổ lô, từ chối cấp mới theo máy.

**Kiến trúc V12.** Trình duyệt chạy ExcelJS trong Web Worker khi người dùng yêu cầu. Tệp gốc ở máy người dùng. Sau xác nhận, frontend gửi dữ liệu JSON qua Gateway đến Spring Boot, ứng dụng dùng một giao dịch PostgreSQL cho cả lô. Khi xuất, frontend phân trang theo cùng bộ lọc và quyền như danh sách. Xem [quy tắc V12](../17-quan-ly-may-va-excel.md).

**Cập nhật Gateway 01/11/2026:** đã thêm container ứng dụng `gateway/`, frontend → Gateway :8081 → backend :8080 → DB. Xem [sơ đồ và IMPL-23–28](../13-api-gateway.md). Backend giữ JWT/phạm vi khoa; mock riêng không có DB. Các sơ đồ/ghi chú hoãn cũ bên dưới là baseline, không thay trạng thái mới. Chưa deploy Gateway online.

**Hiện trạng 01/11/2026:** ứng dụng vẫn là một Spring Boot/JDBC backend và React/TypeScript frontend, phục vụ chung origin khi đóng gói. Đã bổ sung package `care`, `asset`, `stock`, dịch vụ quản trị/catalog cùng frontend `features/workspace`; không tạo microservices/broker/cache. V3 giữ 30 bảng nguồn, thêm chi tiết kiểm kê, ledger kho và sự kiện nghiệp vụ. Token thực tế vẫn qua Bearer/JSON ở bộ nhớ frontend, không dùng cookie. [IMPL-13–22](../12-hoan-thien-nghiep-vu.md) quy định khóa/version và trạng thái. Các đề xuất cookie hoặc cấu trúc tương lai bên dưới thuộc bản chuẩn bị cũ, không mô tả lựa chọn hiện hành. Gateway tiếp tục hoãn.

Trạng thái: kiến trúc đích để review; hiện có backend và frontend demo, chưa có xác nhận nghiệp vụ ngoài nhóm. Phạm vi theo [MVP](../02-pham-vi-mvp.md); nguồn công nghệ là SRC-02, yêu cầu C4/API Gateway là SRC-01.

**Cập nhật frontend:** người dùng yêu cầu làm giao diện demo; agent chọn React 19.3.1/TypeScript/Vite, module theo feature và HTTP client chung. Lựa chọn thực thi ở [FE-01–FE-07](../10-frontend-demo.md) thay các đoạn “React chưa chọn” trong lịch sử đề xuất bên dưới. Browser → frontend local :5173 → proxy `/api` → backend :8080 → PostgreSQL :54329. Proxy local không phải Gateway. Frontend không kết nối trực tiếp DB; token chỉ trong bộ nhớ, refresh single-flight. Khi triển khai thật còn cần máy chủ tệp tĩnh/HTTPS và cấu hình routing.

**Cập nhật backend 18/10:** đã bắt đầu triển khai theo yêu cầu người dùng. Các ADR cũ bên dưới là lịch sử đề xuất; các lựa chọn thực thi hiện tại ở [IMPL-01–IMPL-12](../09-backend-dot-1.md) được ưu tiên khi đối chiếu mã: Spring Boot 3.5.16/Java 21/PostgreSQL, Spring JDBC thay JPA, Flyway và JWT qua header/JSON thay phương án cookie từng cân nhắc. Không tự suy ra các lựa chọn này đã được giảng viên/đại diện bệnh viện phê duyệt. React/Gateway và các module sau vẫn chưa hoàn thành.

Cập nhật 18/10: phạm vi đích đã được người dùng chọn đủ 7 phân hệ/30 bảng. Nhóm 3 người có người FE riêng nhưng cả nhóm chưa biết code; không xem đó là đã chọn React. API Gateway được người dùng hoãn quyết định, chưa được miễn theo môn học. C1/C2 bên dưới là phác thảo đích đã bổ sung tác vụ tài sản/kho; còn cần thống nhất vai trò và xuất nguồn/ảnh đúng cách nộp ở B19-03 trước khi tuyên bố hồ sơ đầy đủ.

## Phương án chính

**Triển khai demo online 19/10:** [Dockerfile](../../Dockerfile) build frontend rồi đưa vào JAR Spring Boot qua Maven `bundle-web`. Trình duyệt gọi UI và API trên cùng Render Web Service; JDBC tới Neon. Chỉ thêm cấu hình `cloud`, không thay quyền/luồng nghiệp vụ hoặc migration. [Hướng dẫn](../11-trien-khai-render-neon.md) phân biệt kiểm chứng local và deploy thật; proxy Vite chỉ dùng phát triển, không chạy trên cloud. Đây không phải API Gateway riêng.

Spring Boot + PostgreSQL với backend tổ chức theo module nghiệp vụ trong một ứng dụng. Nếu nhóm có đủ năng lực frontend, dùng React cho giao diện. Backend một ứng dụng giúp xử lý nhất quán thiết bị–yêu cầu–phiếu sửa chữa và giảm số dịch vụ phải vận hành trong đồ án. Đây là nhận định thiết kế cho phạm vi đề xuất, không phải yêu cầu từ tài liệu môn học.

Các module đích dự kiến: `identity`, `organization`, `catalog`, `equipment`, `maintenance`, `repair`, `asset`, `supply`; module dùng một PostgreSQL và được phân trách nhiệm rõ. `asset` bao gồm dự án/mua sắm/kiểm kê/thanh lý, điều chuyển thuộc `equipment`; `maintenance` gồm bảo hành/bảo trì/kiểm định. Trong mỗi module phân tách HTTP/controller, DTO/validation, service nghiệp vụ và repository/entity. Giao diện gọi API qua hợp đồng OpenAPI, không dùng entity DB làm response hoặc tự quyết định quyền/trạng thái thay backend.

## C1 System Context sơ bộ

Sơ đồ Mermaid dưới đây là phác thảo ngữ cảnh theo C4 để review, chưa phải bộ ảnh/file nguồn theo định dạng giảng viên yêu cầu. Các vai trò đều đang đề xuất; chưa có hệ thống ngoài được xác nhận.

```mermaid
flowchart TB
    A["Quản trị hệ thống"] -->|"Cấp tài khoản và quyền"| S["Hệ thống Quản lý Thiết bị Y tế"]
    B["Cán bộ quản lý thiết bị/tài sản"] -->|"Hồ sơ, danh mục, điều chuyển, mua sắm, kiểm kê, thanh lý"| S
    C["Nhân viên khoa"] -->|"Tra cứu, báo sự cố, đề xuất mua sắm"| S
    D["Kỹ thuật viên"] -->|"Bảo hành, bảo trì, kiểm định và sửa chữa theo quyền"| S
    E["Nhân viên kho có quyền"] -->|"Vật tư, nhập, tồn và cấp phát"| S
```

Trong ranh giới đích: đủ 7 phân hệ nguồn, bao gồm tài khoản, khoa phòng, danh mục, thiết bị/điều chuyển, bảo dưỡng/sửa chữa, tài sản và kho vật tư. Các nhóm vai trò trong hình là đề xuất; quyền duyệt và phạm vi dữ liệu cần Q-05/Q-16. Bên ngoài phạm vi: bệnh án, bảo hiểm, thanh toán, dịch vụ email/cloud storage chưa xác nhận. Không vẽ kết nối bên ngoài như đã có tích hợp.

## C2 Container sơ bộ

```mermaid
flowchart TB
    P["Người dùng đã được cấp tài khoản"] -->|"Thao tác trên trình duyệt"| W
    subgraph SYS["Hệ thống Quản lý Thiết bị Y tế — phương án đề xuất"]
      W["Web UI: React demo đã triển khai\nChạy trong trình duyệt, tệp tĩnh được phục vụ khi triển khai"]
      B["Backend API: Spring Boot\nQuyền, tổ chức, danh mục, thiết bị, bảo dưỡng, tài sản và kho"]
      DB[("Database: PostgreSQL\nMô hình 30 bảng nguồn và bổ sung nghiệp vụ được duyệt")]
      W -->|"HTTPS, REST JSON"| B
      B -->|"JDBC / SQL qua tầng truy cập dữ liệu"| DB
    end
```

Các module trong backend không phải các container C4 riêng vì chưa chạy thành dịch vụ độc lập. Database không mở kết nối trực tiếp từ browser. HTTPS là mục tiêu khi triển khai; môi trường local có thể dùng HTTP và phải ghi rõ giới hạn khi demo.

### API Gateway và các thành phần trong ví dụ môn học

SRC-01 nêu khung API Gateway/routing mock là sản phẩm tuần 3, đồng thời liệt kê mobile, services, cache và message broker ở C2. Ngày 18/10 người dùng quyết định Gateway “tính sau”; giữ đây là mục chưa giải quyết trong báo cáo, không bỏ khỏi checklist hoặc tự nhận API thường đã thay thế. Các thành phần khác vẫn cần Q-04.

- Phương án tối giản: backend có điểm vào REST thống nhất và routing/mock trong giai đoạn thiết kế. **Không tự tuyên bố phương án này tương đương một API Gateway riêng hoặc đã đáp ứng COURSE-10.**
- Nếu Gateway riêng là bắt buộc: thêm container Gateway giữa UI và Backend, thống nhất trách nhiệm routing/xác thực, thêm công việc cấu hình, kiểm thử và phiên bản tương thích Spring Cloud. Không chuyển ngay sang microservices nếu chỉ cần gateway.
- Redis, RabbitMQ, mobile và các dịch vụ ngoài chỉ đưa vào khi xác định trách nhiệm và yêu cầu cụ thể; nếu giảng viên bắt buộc thì cập nhật C2/phạm vi/lịch.

Luồng thay thế khi Gateway riêng được yêu cầu:

```mermaid
flowchart LR
    W["Web UI"] -->|"HTTPS / REST"| G["API Gateway"]
    G -->|"HTTP nội bộ / REST"| B["Spring Boot Backend"]
    B -->|"JDBC / SQL"| D[("PostgreSQL")]
```

## Quyết định dự thảo

| Mã | Lựa chọn đề xuất | Lý do | Trạng thái/điều kiện |
|---|---|---|---|
| ADR-01 | Một backend có các module, một DB | Giảm số dịch vụ phải vận hành cho nhóm mới học; vẫn bao quát đủ phạm vi | Đề xuất; nhóm/scope đã biết, Gateway hoãn |
| ADR-02 | PostgreSQL, migration có phiên bản | Người dùng yêu cầu đánh giá hướng này; kiểu/ràng buộc rõ và có thể kiểm tra từ DB sạch | Chờ Q-10 và phiên bản khi triển khai |
| ADR-03 | Java 21 + Spring Boot bản ổn định tương thích | Điểm xuất phát cho nhóm; không cần phiên bản preview | Đề xuất, chưa khóa phiên bản thư viện |
| ADR-04 | React + TypeScript + công cụ build phù hợp nếu đủ năng lực | Tách UI/API, thuận lợi làm song song với OpenAPI/mock | Chờ Q-06; Vite là phương án build cần kiểm tra khi khởi tạo |
| ADR-05 | JWT access + refresh token theo mô hình SRC-02 nếu chọn SPA | Khớp bảng `user_devices`/`auth_refresh_tokens` và làm rõ vòng đời phiên | Chờ Q-09; không coi bảng nguồn là thiết kế auth hoàn chỉnh |
| ADR-06 | Flyway hoặc công cụ migration tương đương | Mỗi thay đổi schema được lưu và kiểm tra; JPA dùng để ánh xạ | Đề xuất; chọn một công cụ khi triển khai |

Tài liệu Spring Boot hiện tại cho biết Java 17 trở lên được hỗ trợ và Java 21 nằm trong phạm vi tương thích. Phải đối chiếu lại bản Spring Boot được nhóm chọn cùng Spring Security, thư viện OpenAPI và migration; không khóa chỉ vì một phiên bản là mới nhất. [System Requirements](https://docs.spring.io/spring-boot/system-requirements.html), đối chiếu ngày 12/10/2026.

## Đánh giá React

| Tiêu chí | React gọi Spring Boot REST API | Thymeleaf trong Spring Boot |
|---|---|---|
| Học và thiết lập | Cần JavaScript/TypeScript, routing, form và trạng thái tải/lỗi | Ít công cụ hơn nếu nhóm quen Java/HTML |
| Phân công | FE có thể làm song song qua mock/API spec | UI gắn với backend, cần thống nhất template/controller |
| Các màn hình MVP | Phù hợp danh sách, lọc, form và lịch sử tương tác | Đủ cho CRUD và demo nghiệp vụ cơ bản |
| Xác thực | Phải quyết định cookie/token, CSRF/CORS và phiên hết hạn | Session cùng ứng dụng đơn giản hơn nhưng vẫn cần CSRF/quyền |
| Triển khai | Build UI thành tệp tĩnh; có thể phục vụ cùng origin với API | Có thể đóng gói cùng ứng dụng backend |
| Rủi ro đồ án | Tốn thời gian học UI và đồng bộ API nếu chưa quen | Hạn chế cách tách FE/API hơn, nhưng giảm chi phí ban đầu |

Đây là đánh giá của bản thiết kế cho dự án, không phải kết luận phổ quát. **Khuyến nghị có điều kiện**: chọn React khi có người phụ trách FE và đủ thời gian học/kiểm thử; nếu nhóm chủ yếu biết Java và deadline ngắn, cân nhắc Thymeleaf, đồng thời vẫn giữ OpenAPI và sản phẩm REST theo yêu cầu môn học. Quyết định cuối cần Q-06.

Tài liệu React khuyến nghị framework cho ứng dụng mới, đồng thời cho phép khởi tạo từ công cụ build khi có ràng buộc hoặc mục tiêu học tập. Vite + React cho SPA với Spring Boot backend riêng là đề xuất theo ràng buộc đồ án; không dùng lời khuyên này để mặc định Next.js/SSR là bắt buộc. [Creating a React App](https://react.dev/learn/creating-a-react-app), đối chiếu ngày 12/10/2026.

## Bảo mật và dữ liệu cần thống nhất

- Backend thực thi quyền thao tác và phạm vi khoa cho cả danh sách, ID trực tiếp và lịch sử. UI chỉ giúp người dùng nhìn đúng thao tác.
- Mật khẩu dùng BCrypt như SRC-02; refresh token nếu có chỉ lưu hash, quy định hết hạn/rotation/reuse/revocation và hiệu lực token cũ sau logout/khóa.
- Đề xuất refresh token trong cookie HttpOnly/Secure với SameSite thích hợp, access token ngắn hạn ở bộ nhớ của UI nếu chọn JWT; phải thiết kế CSRF/CORS theo cách truyền token thực tế. Không lưu DB password hoặc khóa ký trong frontend/repository.
- Xử lý tiếp nhận/kết thúc sửa chữa trong giao dịch và có cơ chế phát hiện cập nhật cạnh tranh, ví dụ optimistic locking hoặc khóa phù hợp. Cột `version` nếu chọn phải ghi vào thay đổi schema, không coi đã có trong nguồn.
- Không có PII thật trong seed/demo. Không đưa mật khẩu, token hoặc thông tin kết nối nhạy cảm vào log.
- `updated_at` phải do ứng dụng/DB cập nhật đúng; DEFAULT chỉ có nghĩa khi insert, không phải tự cập nhật sau mọi lần sửa.

## Cấu trúc tương lai và sản phẩm còn thiếu

Đề xuất tương lai: `backend/`, `frontend/` nếu React, `database/` hoặc migrations trong backend, `docs/api/openapi.yaml`, `docs/architecture/`, `docs/testing/`. Lượt này chỉ tạo `docs/` và `AGENTS.md`.

Cần tiếp tục tạo Use Case Diagram, Activity, DFD 0/1, Class Diagram, ERD và Sequence cho báo sự cố/tiếp nhận–hoàn tất/refresh token nếu dùng. Chọn PlantUML hoặc Draw.io theo cách nộp được giảng viên chấp thuận, lưu cả nguồn lẫn ảnh. Hai sơ đồ Mermaid trên chưa thay thế các sản phẩm đó.

Đợt 1 dùng view PostgreSQL equipment_operations cho các truy vấn trạng thái, biểu đồ, đối chiếu mua sắm và ảnh chụp kiểm kê. Các giao dịch vẫn khóa dòng equipments khi kiểm định, khắc phục hoặc điều chuyển. Thẻ tổng dùng cùng phản hồi với biểu đồ khoa. [Quy trình](../14-quy-trinh-ban-giao-va-khac-phuc.md).

## Đợt 2 · V10

React gọi [API](../api/contracts-0.2.md) qua Gateway hiện tại. EquipmentLifecycle kiểm tra quyền, thành viên khoa, phiên bản máy và điều kiện nhận. Backend tổng hợp dữ liệu giờ máy và tiền sửa riêng trước khi kết hợp theo khoa và máy để tránh nhân đôi. StockService khóa số dư khi thu hồi, AssetService quyết định quyền duyệt và lưu kết luận kiểm kê riêng. [Quy tắc](../14-quy-trinh-ban-giao-va-khac-phuc.md).

## Phân quyền V11

Backend tính quyền hiệu lực từ vai trò, kiểm tra quyền theo từng thao tác và khóa phiếu trước khi kiểm tra phiên bản. Ý kiến thẩm định và quyết định lưu riêng trong cùng bảng nghiệp vụ. Cập nhật trạng thái và ghi sự kiện trong một giao dịch. [Phân quyền](../15-phan-quyen-va-phe-duyet.md).
