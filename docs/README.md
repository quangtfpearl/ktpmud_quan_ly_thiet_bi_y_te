# Chuẩn bị dự án Quản lý Thiết bị Y tế

Quy trình ngày 02/12/2026 bổ sung nghiệm thu, bàn giao sau sửa và theo dõi việc khắc phục sau bảo trì, kiểm định. [Phân quyền, trạng thái và xử lý dữ liệu lịch sử](14-quy-trinh-ban-giao-va-khac-phuc.md)

**Gateway — cập nhật tiếp theo 01/11/2026:** người dùng đã yêu cầu triển khai. Có module Gateway độc lập và routing/mock; xem [thiết kế và truy vết](13-api-gateway.md), [chạy Gateway](../gateway/README.md), [kiểm chứng](testing/gateway.md). Các ghi chú “Gateway hoãn” phía dưới là lịch sử trước quyết định này.

**Hiện trạng 01/11/2026:** đã bổ sung API/UI cho các phân hệ còn thiếu của bản 0.2. Xem [quy tắc và phạm vi triển khai](12-hoan-thien-nghiep-vu.md), [kiểm chứng](testing/nghiep-vu-0.2.md). Bản Render trước đó đã được người dùng xác nhận chạy; bản mã mới đang kiểm tra local, chưa push/deploy. Các cập nhật ngày 12–19/10 bên dưới là lịch sử, không phải trạng thái hiện hành. Quy tắc nghiệp vụ vẫn là dự thảo cần review.

Ngày lập: 12/10/2026. Cập nhật: 18/10/2026 theo thông tin người dùng. Trạng thái: bản chuẩn bị để nhóm rà soát, chưa phải bộ hồ sơ nghiệm thu hoàn chỉnh.

Bộ tài liệu này tổng hợp yêu cầu môn học, phạm vi, kế hoạch thực hiện và kiến trúc. Người dùng đã chọn làm đủ theo hai file nguồn: toàn bộ 7 phân hệ và mô hình 30 bảng cần được đưa vào thiết kế/kế hoạch. Luồng hồ sơ thiết bị → báo hỏng → sửa chữa là đợt triển khai đầu tiên để có demo, không còn là giới hạn phạm vi cuối cùng.

Nhóm có 3 người: một người tổng hợp báo cáo, người dùng phụ trách backend, một người phụ trách frontend; cả nhóm chưa biết lập trình và dự định dùng AI hỗ trợ. Bản mềm Word cần nộp tối 19/10/2026, chưa biết giờ chốt. Báo cáo quá trình vào tuần sau theo lời người dùng, chưa có ngày cụ thể; có demo chạy được là điểm cộng theo nhận định người dùng, chưa phải điều kiện bắt buộc đã được giảng viên xác nhận. Quyết định triển khai API Gateway được hoãn, không có nghĩa đã được miễn yêu cầu trong SRC-01.

**Đọc trước:** [Kế hoạch nộp báo cáo và chuẩn bị demo](08-ke-hoach-nop-bao-cao-va-demo.md). Chưa có cơ sở cam kết hoàn thành phần mềm đủ 7 phân hệ trước mốc nộp Word.

**Cập nhật backend ngày 18/10:** người dùng đã yêu cầu bắt đầu lập trình. Backend đợt 1 đã chạy local, 2 migrations tạo đủ 30 bảng nguồn, 17 integration tests đạt trên PostgreSQL thật; xem [hướng dẫn backend](../backend/README.md), [quyết định triển khai](09-backend-dot-1.md), [OpenAPI đã xuất](api/openapi.yaml) và [kết quả kiểm thử](testing/backend-dot-1.md). Frontend, bản Word, Gateway và các API phân hệ còn lại chưa hoàn thành.

**Cập nhật tiếp theo — giao diện demo:** theo yêu cầu mới của người dùng, đã tạo React/TypeScript/Vite cho đăng nhập, tổng quan theo quyền, danh sách/thêm/sửa thiết bị, báo hỏng, tiếp nhận/hoàn tất và lịch sử sửa chữa. Xem [chạy giao diện](../frontend/README.md), [quyết định FE](10-frontend-demo.md) và [kiểm thử frontend](testing/frontend-dot-1.md). Câu “frontend chưa hoàn thành” ở bản cập nhật backend phía trên phản ánh thời điểm trước lượt này; hiện có demo, chưa đủ giao diện 7 phân hệ. Bản Word/Gateway và các phân hệ còn lại vẫn chưa hoàn thành.

## Đọc theo thứ tự

**Cập nhật 19/10:** Git đã được khởi tạo, commit đầu đã push lên GitHub; người dùng đã tạo Neon và lưu cấu hình Java. Đang chuẩn bị triển khai Render với JAR chứa frontend, chưa xác nhận link online. Xem [hướng dẫn Render và Neon](11-trien-khai-render-neon.md), [kiểm chứng bản đóng gói](testing/deployment-local.md) và [báo cáo tiến độ Word đã tạo](reports/bao-cao-tien-do-2026-10-19.docx). Các ghi chú chưa có Git/Word trong lịch sử bên dưới phản ánh thời điểm trước cập nhật này; CI chưa có.

| Tài liệu | Nội dung |
|---|---|
| [01-yeu-cau-va-san-pham-ban-giao.md](01-yeu-cau-va-san-pham-ban-giao.md) | Yêu cầu từ tài liệu môn học, sản phẩm phải chuẩn bị và checklist |
| [02-pham-vi-mvp.md](02-pham-vi-mvp.md) | Phạm vi đầy đủ và đợt demo đầu tiên; vai trò và ma trận quyền dự thảo |
| [03-ke-hoach-sprint.md](03-ke-hoach-sprint.md) | Lịch tương đối, nhiệm vụ, phụ thuộc, DoR và DoD |
| [04-product-backlog.md](04-product-backlog.md) | User Stories cho đợt đầu và toàn bộ 7 phân hệ, tiêu chí nghiệm thu dự kiến |
| [SRS_v1.0.md](SRS_v1.0.md) | Khung đặc tả có BR, UR, FR, NFR và ba Use Case được mô tả |
| [RTM.md](RTM.md) | Liên kết yêu cầu, Story, Use Case, module, bảng và ca kiểm thử |
| [architecture/README.md](architecture/README.md) | Đề xuất Spring Boot + PostgreSQL, đánh giá React, C1 và C2 sơ bộ |
| [05-ra-soat-du-lieu.md](05-ra-soat-du-lieu.md) | Đối chiếu 30 bảng, phụ thuộc MVP và vấn đề thiết kế cần xử lý |
| [06-thong-tin-can-xac-nhan.md](06-thong-tin-can-xac-nhan.md) | Các quyết định và thông tin còn thiếu |
| [07-ke-hoach-kiem-thu-va-rui-ro.md](07-ke-hoach-kiem-thu-va-rui-ro.md) | Kế hoạch kiểm thử, rủi ro, nợ kỹ thuật và kiểm chứng sản phẩm AI |
| [08-ke-hoach-nop-bao-cao-va-demo.md](08-ke-hoach-nop-bao-cao-va-demo.md) | Phân công 3 người, ưu tiên nộp Word tối 19/10 và demo báo cáo quá trình |
| [09-backend-dot-1.md](09-backend-dot-1.md) | Các mặc định triển khai và phần backend đã tạo |
| [testing/backend-dot-1.md](testing/backend-dot-1.md) | Môi trường, kết quả và giới hạn kiểm thử backend |
| [10-frontend-demo.md](10-frontend-demo.md) | Phạm vi, công nghệ và cách mở rộng giao diện demo |
| [11-trien-khai-render-neon.md](11-trien-khai-render-neon.md) | Đóng gói và từng bước triển khai lên Render với DB Neon |
| [testing/frontend-dot-1.md](testing/frontend-dot-1.md) | Build, client test và kiểm thử trình duyệt |
| [../AGENTS.md](../AGENTS.md) | Quy ước cho Codex khi làm việc trong dự án |

## Nguồn và cách phân biệt thông tin

- **SRC-01**: [01 Review và các yêu cầu cụ thể c.docx](../01%20Review%20v%C3%A0%20c%C3%A1c%20y%C3%AAu%20c%E1%BA%A7u%20c%E1%BB%A5%20th%E1%BB%83%20c.docx), đã đọc phần yêu cầu Chương 1–2, bảng quy trình 10 bước, hướng dẫn Sprint 1 tuần 2–3 và checklist cuối tuần 3.
- **SRC-02**: [csdl_V1.docx](../csdl_V1.docx), đã đọc tổng quan và toàn bộ 30 bảng. Nội dung ghi phiên bản 2.0, nền tảng Spring Boot & MySQL / PostgreSQL; chưa xác định bản này đã được giảng viên duyệt hay chưa.
- Các đường dẫn giáo trình trong SRC-01 chưa được đối chiếu với phiên bản trực tuyến trong lần chuẩn bị này. SRC-01 nói yêu cầu sẽ cập nhật theo tuần, nên cần xin checklist hiện hành trước khi chốt nộp bài.
- Các sơ đồ PNG có sẵn tại thư mục gốc là sơ đồ chức năng tổng quan, không thay cho C4, DFD, ERD hay UML cần nộp.

Nhãn dùng trong bộ tài liệu:

| Nhãn | Ý nghĩa |
|---|---|
| Nguồn môn học | Yêu cầu được nêu trong SRC-01; cần xác minh phần cập nhật và cách áp dụng cho đề tài |
| Nguồn CSDL | Bảng, trường hoặc ví dụ được nêu trong SRC-02; không tự suy ra quy trình đã được chốt |
| Đề xuất | Lựa chọn của bản chuẩn bị này, chưa được nhóm/giảng viên phê duyệt |
| Cần xác nhận | Thiếu dữ liệu hoặc có mâu thuẫn; có mã Q để theo dõi |
| Chưa thực hiện | Công việc có trong kế hoạch nhưng chưa có sản phẩm hoặc bằng chứng |

## Những gì đã và chưa làm

Đã có tài liệu, backend, frontend demo, migration, OpenAPI và kiểm thử đợt 1. Java/Maven/PostgreSQL local nằm trong thư mục công cụ của dự án; frontend dùng Node runtime sẵn trong Codex, có script chuẩn bị portable cho máy khác. Dữ liệu và secret local bị Git bỏ qua. Chưa khởi tạo Git/CI hoặc bản Word; chưa khảo sát bệnh viện, đo hiệu năng hoặc hoàn thiện bộ sơ đồ nguồn/ảnh theo yêu cầu báo cáo.

SRS, RTM, backlog và sơ đồ kiến trúc hiện là bản dự thảo liên kết với nhau. Chúng chưa đáp ứng toàn bộ checklist nghiệm thu của SRC-01: Use Case còn cần bổ sung, NFR còn cần thống nhất, và các sơ đồ/DDL/OpenAPI/CI còn phải được tạo và kiểm tra ở bước tiếp theo.

## Việc cần chốt trước

1. Tên/MSV, số giờ mỗi người; giờ nộp Word, mẫu báo cáo và ngày báo cáo quá trình? Nhóm 3 người và mốc tối 19/10 đã biết. Q-01, Q-02.
2. Phạm vi đủ theo nguồn đã được người dùng chọn; các quy tắc nghiệp vụ vẫn cần làm rõ, không cắt phân hệ sau demo đầu tiên. Q-03.
3. API Gateway đã hoãn quyết định theo người dùng; cách đáp ứng và các thành phần khác vẫn cần đối chiếu giảng viên. Q-04.
4. Ai được xem/sửa dữ liệu của từng khoa và duyệt các phiếu? Q-05.
5. React đã được chọn ở mức triển khai demo bởi agent theo yêu cầu làm frontend; cách triển khai thật và ràng buộc giảng viên chưa xác nhận. Q-06; xem FE-01.

Các câu hỏi khác, người cần trả lời và ảnh hưởng được ghi trong [sổ thông tin cần xác nhận](06-thong-tin-can-xac-nhan.md).

[Đợt 2 trên bản local](14-quy-trinh-ban-giao-va-khac-phuc.md) gồm nghiệm thu máy mới, phê duyệt độc lập, nhật ký và biểu đồ, thu hồi lô và kết luận kiểm kê. Xem [kết quả kiểm tra](testing/nghiep-vu-0.2.md).

[Năm vai trò và hai bước phê duyệt](15-phan-quyen-va-phe-duyet.md) áp dụng từ V11, thay thế các quyền Admin và quyền quyết định cũ về mua sắm, thanh lý.
