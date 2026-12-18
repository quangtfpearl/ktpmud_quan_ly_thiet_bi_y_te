# Đặc tả yêu cầu hệ thống Quản lý Thiết bị Y tế

## Phạm vi hiện hành từ V12

FR-16, FR-18, FR-19 và FR-20 đã ngừng áp dụng. Gỡ toàn bộ giao diện và API điều chuyển, mua sắm, kiểm kê, thanh lý. Giữ dữ liệu cũ và mã yêu cầu để đối chiếu. Việc nhận thiết bị mới và bàn giao sau sửa chữa vẫn áp dụng.

- FR-29. Người có quyền đọc và ghi thiết bị trong phạm vi quản lý được xóa mềm, xem lại và khôi phục hồ sơ. Lưu lý do, người và thời điểm. Kiểm tra phiên bản, chặn xóa khi còn nghiệp vụ đang xử lý theo [quy tắc chi tiết](17-quan-ly-may-va-excel.md).
- FR-30. Nhập thêm máy từ Excel sau khi kiểm tra, xem trước và xác nhận. Không ghi đè, không lưu dở một phần.
- FR-31. Xuất ra .xlsx toàn bộ kết quả theo bộ lọc và quyền đọc, kể cả các trang tiếp theo. Truy cập hồ sơ đã xóa cần thêm quyền ghi.

- FR-32. Dùng một ô để tìm và chọn thiết bị hoặc nhân sự theo phạm vi được cấp. Cho phép chọn bằng chuột hoặc bàn phím và bỏ lựa chọn. Chỉ dùng ID của kết quả đã chọn.

FR-23 chỉ cấp vật tư cho khoa. Phiếu mới bắt buộc có khoa nhận và không được gắn thiết bị nhận. Hệ thống giữ thứ tự ưu tiên lô còn hạn gần nhất, chặn lô quá hạn hoặc thu hồi và bảo toàn lịch sử cấp cũ. [Quy tắc vận hành](14-quy-trinh-ban-giao-va-khac-phuc.md)

**Bổ sung bản triển khai 02/12/2026.** FR-10/11 lưu nghiệm thu độc lập và bàn giao sau sửa. FR-14/15 theo dõi việc khắc phục sau bảo trì hoặc kiểm định không đạt. [Trạng thái, quyền dự thảo và ngoại lệ](14-quy-trinh-ban-giao-va-khac-phuc.md)

**Cập nhật Gateway tiếp theo 01/11/2026:** COURSE-10/T01-10 có module Gateway MVC, routing thật và fixture mock riêng theo [IMPL-23–28](13-api-gateway.md). Hợp đồng nghiệp vụ FR-01–28 giữ nguyên; NFR-01/02/06 được kiểm tra thêm qua Gateway. Quyết định hoãn trước đây được thay thế theo yêu cầu trực tiếp, chưa coi toàn bộ checklist môn học đã nghiệm thu.

**Cập nhật triển khai 01/11/2026:** FR-02–04, FR-07 và FR-12–28 đã có API/giao diện theo [IMPL-13–22](12-hoan-thien-nghiep-vu.md). Phạm vi không đổi; các mặc định duyệt, kiểm kê, kho, lịch kỹ thuật là lựa chọn thực thi cần review, chưa phải yêu cầu được giảng viên/bệnh viện chốt. Bộ quyền là danh mục do server định nghĩa; UI cho gán quyền vào vai trò, không tạo mã quyền tùy ý không có handler. Các trạng thái chưa triển khai/chưa chạy trong baseline cũ bên dưới được đối chiếu với [bằng chứng mới](testing/nghiep-vu-0.2.md), không tự chuyển mọi TC thành đạt. NFR-04 vẫn TBD, Gateway hoãn và bộ tài liệu vẫn là dự thảo.

Phiên bản tài liệu: 1.0 dự thảo chuẩn bị ngày 12/10/2026, cập nhật phạm vi ngày 18/10. Chưa được giảng viên nghiệm thu. Tên file giữ theo SRC-01; không biểu thị tài liệu đã hoàn chỉnh theo tiêu chuẩn.

Sau yêu cầu bắt đầu backend ngày 18/10, FR-01–FR-11 có bản triển khai đầu tiên với các mặc định [IMPL](09-backend-dot-1.md). Token đợt này truyền qua header/JSON, không phải cookie. Một yêu cầu mở/thiết bị, một phiếu/yêu cầu, đổi trạng thái theo IMPL-06/07 là lựa chọn demo chưa được nghiệp vụ ngoài nhóm xác nhận. Kết quả thật xem [test report](testing/backend-dot-1.md); các đoạn “chưa chạy” bên dưới mô tả baseline đặc tả ban đầu, không thay cho cập nhật này.

## 1 Giới thiệu

**Cập nhật đóng gói 19/10:** bổ sung khả năng phục vụ web/API cùng JAR và profile cloud cho NFR-06; các API vẫn chịu NFR-01/02. Không thêm FR nghiệp vụ hoặc tự thay đổi yêu cầu Gateway. Render + Neon đang ở bước chuẩn bị, chưa nghiệm thu online; xem [hướng dẫn](11-trien-khai-render-neon.md) và [kiểm chứng local](testing/deployment-local.md).

**Cập nhật giao diện demo:** đã triển khai các màn hình cho FR-01, FR-05/06, FR-08–FR-11 theo [FE-01–FE-07](10-frontend-demo.md). React/TypeScript là lựa chọn thực thi của agent theo yêu cầu làm frontend, chưa phải ràng buộc từ giảng viên. Dùng lại các IMPL hiện tại; chưa mở rộng quy tắc nghiệp vụ hay coi các FR khác đã hoàn thành. Xem truy vết màn hình và bằng chứng tại tài liệu FE/RTM.

### 1.1 Mục đích và phạm vi

Đặc tả đầu vào cho hệ thống đủ 7 phân hệ và mô hình 30 bảng theo lựa chọn của người dùng ngày 18/10. Hồ sơ thiết bị và xử lý sự cố/sửa chữa là đợt demo đầu tiên. Vai trò, quy tắc chi tiết và các FR suy ra từ cấu trúc CSDL vẫn là đề xuất để kiểm chứng; phạm vi đầy đủ đã được người dùng chọn, không hỏi lại có làm đủ hay không. Sản phẩm hướng đến đồ án môn học, chưa có yêu cầu triển khai vận hành thực tế tại bệnh viện.

### 1.2 Nguồn và thuật ngữ

Nguồn SRC-01/SRC-02 được định nghĩa trong [README](README.md). FR: yêu cầu chức năng; NFR: yêu cầu phi chức năng; US: User Story; UC: Use Case; TC: ca kiểm thử; RTM: ma trận truy vết; MVP: phạm vi sản phẩm tối thiểu đề xuất.

`devices` là danh mục chủng loại máy; `equipments` là từng thiết bị tài sản; `user_devices` là thiết bị đăng nhập. Không dùng lẫn ba khái niệm này.

## 2 Mô tả tổng thể

### 2.1 Bối cảnh và các bên liên quan

Giả thuyết nghiệp vụ: cần một nguồn dữ liệu tập trung về thiết bị, khoa quản lý, người phụ trách và quá trình sửa chữa. Chưa có bằng chứng về quy trình thủ công, tổn thất hoặc đối thủ hiện tại. Công việc khảo sát là T00-02.

Customer dự kiến: đại diện đơn vị quản lý trang thiết bị/ban quản lý của bệnh viện; End-user dự kiến: cán bộ quản lý, nhân viên khoa và kỹ thuật viên. Quản trị hệ thống là vai trò kỹ thuật. Giảng viên là bên đánh giá đồ án. Nhóm phải xác nhận người đại diện cụ thể, không tự coi giảng viên là khách hàng vận hành.

### 2.2 Ràng buộc và phụ thuộc

- SRC-01 yêu cầu mô hình hóa, SRS/RTM, BDD và bằng chứng kiểm thử; xem [bảng sản phẩm](01-yeu-cau-va-san-pham-ban-giao.md).
- SRC-02 nêu Spring Boot & MySQL/PostgreSQL. Kiến trúc Spring Boot + PostgreSQL đang được đề xuất theo yêu cầu chuẩn bị của người dùng; phiên bản và giao diện chưa chốt.
- Phạm vi đích đủ 30 bảng/7 phân hệ đã được người dùng chọn Q-03. Gateway hoãn quyết định theo người dùng; yêu cầu nguồn còn tồn tại. Cache/message broker/mobile vẫn cần làm rõ Q-04.
- Các ví dụ trong CSDL không phải dữ liệu khảo sát hoặc quy tắc đã phê duyệt.
- Phiên bản API/DB/framework chỉ khóa khi bắt đầu triển khai và đã kiểm tra tương thích.

## 3 Yêu cầu nghiệp vụ và người dùng dự thảo

| Mã BR | Mục tiêu đề xuất | Cách nghiệm thu dự kiến |
|---|---|---|
| BR-01 | Theo dõi tập trung hồ sơ, khoa quản lý và người phụ trách thiết bị | Demo nhập/tra cứu/phân công, đối chiếu dữ liệu đọc lại |
| BR-02 | Theo dõi sự cố từ báo hỏng đến ghi nhận sửa chữa | Demo luồng khép kín với lỗi/quyền và lịch sử |
| BR-03 | Giới hạn dữ liệu và thao tác theo quyền | Thử API trái quyền, phạm vi liên khoa và tài khoản khóa |
| BR-04 | Theo dõi bảo hành, bảo trì và kiểm định thiết bị | Đối chiếu kế hoạch, lần thực hiện, kỳ kiểm định và chứng nhận |
| BR-05 | Theo dõi biến động tài sản từ mua sắm, điều chuyển, kiểm kê đến thanh lý | Đối chiếu hồ sơ/trạng thái/lịch sử và quyền của từng bước |
| BR-06 | Theo dõi danh mục vật tư, nguồn nhập, tồn và cấp phát | Đối chiếu giao dịch kho với tồn, kiểm tra chống tồn âm |

| Mã UR | Nhu cầu đề xuất | Vai trò |
|---|---|---|
| UR-01 | Cấp tài khoản, vai trò và chuẩn bị đơn vị/danh mục | Quản trị hệ thống |
| UR-02 | Nhập, tìm và gán người phụ trách thiết bị | Cán bộ quản lý thiết bị |
| UR-03 | Tìm thiết bị thuộc khoa, báo sự cố và xem tình trạng xử lý | Nhân viên khoa |
| UR-04 | Tiếp nhận, sửa chữa, bảo trì và theo dõi kết quả kỹ thuật | Kỹ thuật viên |
| UR-05 | Quản lý vật tư, nhập/tồn và cấp phát | Nhân viên kho có quyền, vai trò chi tiết chờ Q-05 |

## 4 Yêu cầu chức năng dự thảo

Nguồn CSDL cho các chức năng là khả năng dữ liệu hỗ trợ, không phải xác nhận quy trình vận hành. Mỗi FR có chi tiết AC tại [backlog](04-product-backlog.md) và đường truy vết ở [RTM](RTM.md).

| Mã | Yêu cầu đề xuất | Nguồn dữ liệu | Câu hỏi liên quan |
|---|---|---|---|
| FR-01 | Xác thực người dùng hoạt động và đăng xuất phiên | `users`, `user_devices`, `auth_refresh_tokens` nếu JWT | Q-09 |
| FR-02 | Cấp/khóa tài khoản, gán vai trò; từ chối thao tác không được cấp | `users`, `roles`, `permissions`, bảng liên kết | Q-05, Q-09 |
| FR-03 | Quản lý khoa cơ bản và phân công nhân sự phục vụ kiểm tra phạm vi | `departments`, `department_users` | Q-05, Q-11 |
| FR-04 | Tra cứu nhóm, chủng loại, đơn vị và NCC để nhập thiết bị | `equipment_categories`, `devices`, `units`, `providers` | Q-03 |
| FR-05 | Thêm/chỉnh hồ sơ; mã duy nhất, kiểm tra bắt buộc và tham chiếu | `equipments`, các bảng danh mục/khoa | Q-10 |
| FR-06 | Tìm mã/tên, lọc khoa/trạng thái, phân trang và đọc chi tiết trong phạm vi | `equipments`, `department_users` | Q-05, Q-08 |
| FR-07 | Gán người phụ trách/vận hành và đọc lại quan hệ | `equipment_users`, `users`, `equipments` | Q-11 |
| FR-08 | Báo sự cố hợp lệ trong phạm vi được cấp | `repair_requests`, `equipments`, `users` | Q-05, Q-07 |
| FR-09 | Tiếp nhận yêu cầu đang chờ và tạo phiếu sửa chữa nhất quán | `repair_requests`, `repairs` | Q-07 |
| FR-10 | Lưu kết quả/chi phí/thời gian và kết thúc xử lý theo quy tắc | `repairs`, `repair_requests`, `equipments`; có phần schema cần bổ sung | Q-07 |
| FR-11 | Xem lịch sử yêu cầu/phiếu sửa chữa của thiết bị có quyền đọc | `repair_requests`, `repairs`, `equipments` | Q-05, Q-07 |

Không tự suy ra yêu cầu CRUD/xóa cho mọi bảng. Không áp dụng công thức khấu hao, rủi ro pháp lý hoặc chuẩn kiểm định từ tên trường khi chưa có yêu cầu.

### Chức năng các đợt tiếp theo trong phạm vi đầy đủ

| Mã | Chức năng đề xuất để đáp ứng phạm vi | Bảng/điều chỉnh dữ liệu liên quan | Câu hỏi còn mở |
|---|---|---|---|
| FR-12 | ghi thời hạn và điều khoản bảo hành; tra cứu đúng đơn vị và thời gian được bảo hành | warranties, equipments, providers | Q-05, Q-10, Q-16 |
| FR-13 | lập kế hoạch và chu kỳ bảo trì; chuẩn bị công việc bảo dưỡng thiết bị | maintenances, equipments, providers | Q-05, Q-10, Q-16 |
| FR-14 | ghi ngày, người thực hiện và kết quả bảo trì; theo dõi việc đã làm so với kế hoạch | maintenance_logs, maintenances, users | Q-05, Q-10, Q-16 |
| FR-15 | lưu ngày kiểm định, kỳ tiếp theo và chứng nhận; theo dõi lịch sử an toàn thiết bị | equipment_inspections, equipments | Q-05, Q-10, Q-16 |
| FR-16 | **Đã dừng.** Lập phiếu và xử lý điều chuyển theo quyền. Chỉ duyệt từ ngày điều chuyển tính theo giờ Việt Nam. Giữ khoa quản lý và lịch sử điều chuyển nhất quán. | equipment_transfers, equipments, departments; trường duyệt cần bổ sung | Q-05, Q-10, Q-16 |
| FR-17 | quản lý thông tin dự án và gắn thiết bị; truy vết nguồn mua sắm của tài sản | projects, equipments | Q-05, Q-10, Q-16 |
| FR-18 | **Đã dừng.** lập và theo dõi phiếu mua sắm; ghi nhận nhu cầu trang bị của khoa | procurement_requests, departments, users; thông tin duyệt cần chốt | Q-05, Q-10, Q-16 |
| FR-19 | **Đã dừng.** ghi kết quả từng thiết bị trong một đợt kiểm kê; đối chiếu thực tế với hồ sơ | inventories, equipments; cần bổ sung chi tiết kiểm kê D-09 | Q-05, Q-10, Q-16 |
| FR-20 | **Đã dừng.** lập và kết thúc hồ sơ thanh lý; theo dõi tài sản kết thúc sử dụng và giá trị thu hồi | liquidations, equipments; duyệt và trạng thái đích cần chốt | Q-05, Q-10, Q-16 |
| FR-21 | quản lý mã vật tư và đơn vị tính; nhận diện thống nhất vật tư hoặc phụ tùng | supply_categories, units | Q-05, Q-10, Q-16 |
| FR-22 | ghi nhận nguồn tăng tồn và mức tối thiểu; đối chiếu tồn kho và phát hiện thiếu vật tư | supplies_inventory, supply_categories; cần mô hình nhập/ledger D-10 | Q-05, Q-10, Q-16 |
| FR-23 | Cấp vật tư theo khoa, kiểm tra số lượng khả dụng và truy vết lô | supply_allocations, supplies_inventory, supply_categories, departments | Q-05, Q-10, Q-16 |
| FR-24 | quản lý thông tin nhà cung cấp và nhóm thiết bị phục vụ; chọn đối tác phù hợp với thiết bị | providers, provider_categories, equipment_categories | Q-05, Q-10, Q-16 |
| FR-25 | tạo và chỉnh nhóm, chủng loại và đơn vị; bổ sung dữ liệu cho hồ sơ mà không phải sửa seed | equipment_categories, devices, units | Q-05, Q-10, Q-16 |
| FR-26 | xem và thu hồi phiên thuộc tài khoản; kiểm soát thiết bị còn được truy cập | user_devices, auth_refresh_tokens, users | Q-05, Q-10, Q-16, Q-09 |
| FR-27 | quản lý danh mục vai trò, quyền và liên kết; phân quyền nhất quán cho các phân hệ | roles, permissions, role_permissions, user_roles | Q-05, Q-10, Q-16 |
| FR-28 | quản lý khoa cấp trên, trưởng khoa và thời kỳ công tác; theo dõi cơ cấu và phân công theo thời gian | departments, department_users, users; khóa thời kỳ cần rà D-06 | Q-05, Q-10, Q-16 |

FR-01–FR-11 mô tả đợt đầu. FR-12–FR-28 ở bảng bổ sung bao quát các phân hệ còn lại trong phạm vi đích; chức năng đã nằm trong kế hoạch nhưng chi tiết quyền, chuyển trạng thái và thay đổi schema vẫn cần review. Không có chức năng nào được đánh dấu đã triển khai.

## 5 Yêu cầu phi chức năng đề xuất

SRC-01 yêu cầu định lượng theo ISO 25010/URPS+. Phân loại bên dưới là nhóm chất lượng dùng để chuẩn bị, chưa tuyên bố tuân thủ đầy đủ một phiên bản tiêu chuẩn. Các ngưỡng còn thiếu phải chốt cùng phương pháp đo.

| Mã | Nhóm | Tiêu chí đề xuất | Phương pháp đo/kiểm tra | Trạng thái |
|---|---|---|---|---|
| NFR-01 | Bảo mật | Mọi API cần quyền phải kiểm tra ở backend; không trả dữ liệu ngoài khoa được cấp | Danh sách route/quyền và test trực tiếp API hợp lệ/trái quyền/liên khoa | Cần Q-05 chốt quyền; tiêu chí không rò dữ liệu đề xuất |
| NFR-02 | Bảo mật | Không lưu mật khẩu rõ; không trả password/password hash; token chỉ truyền theo hợp đồng xác thực và không ghi log; BCrypt cho mật khẩu; refresh token chỉ lưu hash nếu dùng | Kiểm tra schema, response, log và luồng xác thực | BCrypt/hash token có trong SRC-02; chi tiết auth chờ Q-09 |
| NFR-03 | Tin cậy/toàn vẹn | Lưu phiếu và cập nhật yêu cầu/thiết bị có tính nguyên tử; không tạo quan hệ mồ côi | Test rollback, FK/check và cập nhật cạnh tranh trên PostgreSQL | Đề xuất; quy tắc chờ Q-07/Q-10 |
| NFR-04 | Hiệu năng | Mục tiêu p95 API danh sách = TBD; số người đồng thời = TBD; số hồ sơ = TBD | Đo trên môi trường/dữ liệu/tải cố định; báo cáo p95 và lỗi | Chưa có con số trong nguồn; Q-08 |
| NFR-05 | Khả dụng giao diện | Người dùng hoàn thành demo chính; trạng thái tải/rỗng/lỗi rõ, dùng bàn phím được | Thử thao tác bởi người ngoài nhóm; tỉ lệ/thời gian đạt = TBD | Đề xuất; Q-08 |
| NFR-06 | Bảo trì/chuyển giao | Có thể tạo DB và chạy app từ hướng dẫn; phiên bản và cấu hình được ghi | Người khác thử cài từ đầu; lưu kết quả và vấn đề | Yêu cầu chuyển giao trong SRC-01; cách kiểm tra đề xuất |

Không tự cam kết uptime 99,9%, API dưới một ngưỡng cố định, AES-256 mọi dữ liệu, hoặc coverage 80% khi chưa có cơ sở/đồng thuận. Coverage sẽ báo cáo theo kết quả thật; mục tiêu nếu giảng viên quy định được bổ sung sau.

## 6 Giao diện và hợp đồng tích hợp

Màn hình dự kiến: đăng nhập; tài khoản/vai trò; khoa/nhân sự; danh sách/chi tiết/nhập thiết bị; người phụ trách; tạo/danh sách sự cố; tiếp nhận/ghi sửa chữa; lịch sử.

REST JSON là giao thức đề xuất. OpenAPI 3.0 sẽ mô tả schema request/response, phân trang, security và lỗi. Dự kiến dùng 400 dữ liệu sai, 401 thiếu/hỏng xác thực, 403 vượt quyền, 404 không tìm thấy, 409 trùng/xung đột; lựa chọn 403/404 cho dữ liệu ngoài khoa cần chốt. Đây chưa phải API spec thực thi.

Browser không kết nối trực tiếp PostgreSQL. Tích hợp email/cloud storage/BHXH/thanh toán chưa thuộc phạm vi đã chọn.

## 7 Use Case mẫu được mô tả

Ba Use Case dưới đây hỗ trợ luồng demo. UC-01–UC-08, UC-10 và UC-12 vẫn cần bảng đặc tả riêng ở T01-02. Chưa có Use Case Diagram hoặc Activity/Sequence hoàn chỉnh.

### UC-06 Lưu hồ sơ thiết bị

- Tác nhân: cán bộ quản lý có quyền `equipment:create`/`equipment:update` đề xuất.
- Tiền điều kiện: đã xác thực; khoa/chủng loại tồn tại; tham chiếu tùy chọn hợp lệ nếu được cung cấp.
- Kích hoạt: chọn thêm mới hoặc chỉnh một hồ sơ được phép.
- Luồng chính: nhập trường → kiểm tra quyền/dữ liệu → lưu có ràng buộc mã duy nhất → đọc lại hồ sơ.
- Luồng phụ: các trường tùy chọn có thể để trống; chọn danh mục không có dữ liệu thì hướng dẫn chuẩn bị danh mục.
- Ngoại lệ: mã trùng, thiếu tên/khoa/chủng loại, tham chiếu không tồn tại, tiền âm, xung đột cập nhật; trả lỗi và không lưu dở dang.
- Hậu điều kiện thành công: hồ sơ hợp lệ được lưu; liên kết lịch sử giữ nguyên khi chỉnh.
- Hậu điều kiện lỗi: dữ liệu không thay đổi; không xóa thiết bị khác hoặc bản ghi liên quan.

### UC-09 Báo sự cố

- Tác nhân: nhân viên khoa có quyền báo sự cố trong phạm vi được cấp.
- Tiền điều kiện: phiên hoạt động, thiết bị tồn tại và thuộc phạm vi, mô tả không rỗng.
- Luồng chính: chọn thiết bị → mô tả/ưu tiên → backend kiểm tra quyền → lấy người báo từ phiên và thời gian máy chủ → lưu `CHO_XU_LY` → trả mã yêu cầu.
- Luồng phụ: hồ sơ không có lịch sử sự cố vẫn được báo; danh sách tìm kiếm rỗng thì chưa tạo yêu cầu.
- Ngoại lệ: thiết bị ngoài phạm vi, mô tả rỗng, ưu tiên không hợp lệ, thiết bị đã thanh lý nếu được đưa vào quy tắc; từ chối và không ghi yêu cầu.
- Hậu điều kiện thành công: yêu cầu có liên kết người/thiết bị và trạng thái ban đầu.
- Hậu điều kiện lỗi: không có yêu cầu mới. Có cho báo nhiều sự cố đang mở cùng thiết bị và tự đổi trạng thái HONG hay không: Q-07.

### UC-11 Kết thúc sửa chữa

- Tác nhân: kỹ thuật viên có quyền xử lý theo phân công đã chốt.
- Tiền điều kiện: yêu cầu đang `DANG_SUA`; phiếu liên kết cùng thiết bị; dữ liệu kết quả đủ theo schema đã duyệt.
- Khi kỹ thuật viên ghi kết quả phục hồi, phiếu chuyển sang chờ nghiệm thu. Người có quyền kiểm tra độc lập ghi nhận đạt hoặc trả lại sửa. Nhân viên khoa xác nhận nhận máy sau khi các việc khắc phục mở đã được xử lý. Bước nhận máy hoàn tất phiếu và chuyển thiết bị sang đang sử dụng trong cùng giao dịch.
- Luồng phụ: sửa chưa phục hồi được thiết bị vẫn có thể kết thúc một lần xử lý theo quy tắc; trạng thái thiết bị không tự chuyển `DANG_SU_DUNG`.
- Ngoại lệ: tiền âm, ngày kết thúc trước ngày bắt đầu, sai thiết bị, đã đóng/cập nhật bởi người khác hoặc lỗi ghi DB; từ chối/rollback toàn bộ.
- Hậu điều kiện thành công: dữ liệu phiếu/yêu cầu/thiết bị nhất quán, lịch sử đọc lại đúng.
- Hậu điều kiện lỗi: không có thay đổi một phần. Kết quả, mở lại, nhiều lần sửa và người xử lý: Q-07.

## 8 Xác minh và phần chưa hoàn chỉnh

TC-01–TC-58 và TC-NFR-01–TC-NFR-06 hiện chỉ là ca thử dự kiến. RTM thể hiện liên kết thiết kế dự thảo cho các đợt; chưa có kết quả pass/fail. Các UC-13–UC-29 mới có mã và đích nghiệp vụ, chưa có bảng đặc tả đầy đủ.

Để hoàn thiện cần khảo sát/Charter, chốt các Q trọng yếu, bổ sung mọi đặc tả Use Case, UML/C4/DFD/ERD, schema PostgreSQL/OpenAPI, kiểm tra INVEST/3NF và cập nhật SRS khớp sản phẩm thực tế. Mọi thay đổi phạm vi cập nhật đồng thời SRS, backlog, RTM và kế hoạch.

FR-18 (04/12/2026). Người có quyền đọc thiết bị và quản lý tài sản xem tổng dự toán của các phiếu chờ theo khoa trong phạm vi được giao, đối chiếu số máy cùng loại và duyệt hoặc từ chối theo quy trình hiện tại. Mọi quyết định lưu người thực hiện, thời điểm và phiên bản phiếu.

FR-06 bổ sung ngày 04/12/2026. Trang Tổng quan hiển thị số máy theo khoa và trạng thái trong phạm vi đọc thiết bị của người dùng. Người xem lọc theo loại máy để so sánh các khoa. Khi chọn một khoa, phần chi tiết hiển thị mọi loại máy hiện có của khoa và tỷ lệ từng trạng thái trong mỗi loại. Thiết bị đã thanh lý được loại khỏi cả hai biểu đồ.

Trên Tổng quan, ADMIN và EQUIPMENT_MANAGER so sánh khoa và đối chiếu đề xuất mua sắm, TECHNICIAN theo dõi phiếu sửa chữa, DEPARTMENT_STAFF xem từng loại thiết bị tại khoa có phân công hiện hành. Các dữ liệu vẫn yêu cầu quyền đọc tương ứng tại API.

## Quy tắc bổ sung đợt 1

- FR-06/15/16/18. Khi còn khắc phục do kiểm định không đạt, máy chưa thanh lý hiển thị tạm ngừng và không được tính là đang sử dụng. Lập, duyệt và nhận điều chuyển đều kiểm tra điều kiện này. Tổng quan loại máy đã thanh lý.
- FR-10/11. Trường hợp chưa phục hồi cho phép hẹn và tiếp tục trên cùng phiếu. Kết luận không thể sửa giữ máy hỏng và không tạo quyết định thanh lý.
- FR-12–15. Lịch phân trang và lọc theo loại, ngày Việt Nam, không bỏ mốc khi có hơn 100 dòng. [Chi tiết quy trình](14-quy-trinh-ban-giao-va-khac-phuc.md).

## Bổ sung nghiệp vụ đợt 2 trên bản local

FR-05 yêu cầu nghiệm thu độc lập và khoa xác nhận trước khi dùng máy mới. FR-06 và FR-10 bổ sung nhật ký giờ máy và thống kê chi phí theo khoa. FR-16, FR-18 và FR-20 chặn người lập tự duyệt hoặc từ chối phiếu. FR-19 bổ sung kết luận riêng cho chênh lệch sau đóng đợt. FR-22 và FR-23 loại lô thu hồi khỏi tồn khả dụng và đối chiếu theo lần cấp. [Quy tắc chi tiết](14-quy-trinh-ban-giao-va-khac-phuc.md) và [truy vết](RTM.md).

## Phân quyền từ V11

FR-16 giữ phê duyệt điều chuyển độc lập. FR-18 và FR-20 tách người lập, quản lý thẩm định và Ban giám đốc quyết định. FR-26/27 tách quản trị hệ thống khỏi quyết định nghiệp vụ. Xem [ma trận quyền và các ngoại lệ](15-phan-quyen-va-phe-duyet.md).
