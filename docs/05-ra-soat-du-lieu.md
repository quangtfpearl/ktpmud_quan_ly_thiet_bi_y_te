# Rà soát thiết kế dữ liệu

**Schema V12.** [Migration](../backend/src/main/resources/db/migration/V12__equipment_archive.sql) thêm archived_at, archived_by, archive_reason vào equipments và view equipment_operations. Ghi lịch sử xóa và khôi phục vào operation_events. Mã máy vẫn duy nhất. Giữ bảng procurement_requests, liquidations cho dữ liệu cũ và gỡ hai quyền tương ứng. Các bảng equipment_transfers, inventories và inventory_items giữ nguyên để bảo toàn lịch sử. Cấp phát mới bắt buộc department_id và để trống equipment_id. Dữ liệu cũ theo máy được giữ nguyên để truy xuất lô.

V7 bổ sung stock_lots và stock_movement_lots. Số lô duy nhất trong từng mã vật tư. Mỗi dòng phân bổ liên kết một bút toán với một lô và số lượng tương ứng. Migration giữ nguyên các bút toán và số dư trước V7.

V4 bổ sung nghiệm thu và bàn giao trên từng lần sửa, V5 liên kết việc khắc phục với nhật ký hoặc bản kiểm định gốc và bằng chứng kiểm tra lại, V6 bổ sung kết quả giao nhận trên phiếu điều chuyển. [Quy tắc dữ liệu và cách giữ lịch sử](14-quy-trinh-ban-giao-va-khac-phuc.md)

**Cập nhật 01/11/2026:** V3 bổ sung `inventory_items` cho D-09, `stock_movements` cho D-10, `operation_events` và trường duyệt/version cho các luồng còn thiếu. Giữ đủ 30 bảng nguồn, thêm 3 bảng, không đổi V1/V2. Thiết kế đích mới được mô tả tại [bản 0.2](12-hoan-thien-nghiep-vu.md); đây là giải pháp triển khai dự thảo, không tuyên bố đã duyệt 3NF hoặc nghiệm thu dữ liệu. Nâng cấp V2→V3 được kiểm chứng trên PostgreSQL riêng.

Nguồn: toàn bộ 30 bảng trong SRC-02. Đây là sổ rà soát thiết kế; từ đợt backend 18/10 đã có migration V1/V2 chạy thành công trên PostgreSQL 14.22, xem [bằng chứng](testing/backend-dot-1.md) và [thay đổi dữ liệu](09-backend-dot-1.md). ERD/từ điển đích vẫn chưa hoàn chỉnh; việc tạo được bảng chưa đủ để kết luận 3NF nếu chưa kiểm tra khóa ứng viên/phụ thuộc hàm. Bảng vấn đề bên dưới giữ quan sát nguồn, không mặc định tất cả đã được sửa.

Cập nhật 18/10: người dùng chọn thiết kế/sản phẩm đủ theo nguồn. Toàn bộ 30 bảng trong bảng bên dưới thuộc phạm vi đích; cột MVP/sau MVP chỉ mô tả thứ tự đề xuất ban đầu, không còn là lý do cắt chức năng. D-09–D-11 phải được xử lý khi triển khai kiểm kê/kho/điều chuyển; không còn là phần mở rộng tùy chọn. Không tự nhận đúng 30 bảng là đủ nếu phải bổ sung chi tiết kiểm kê hoặc ledger để nghiệp vụ hoạt động.

## Danh mục bảng và phạm vi

| Phân hệ | Bảng từ nguồn | Thứ tự đợt đầu; tất cả vẫn thuộc phạm vi đích |
|---|---|---|
| Người dùng/quyền, 7 bảng | users, roles, permissions, user_roles, role_permissions, user_devices, auth_refresh_tokens | 5 bảng quyền/tài khoản; thêm 2 bảng phiên khi chọn JWT theo SRC-02 |
| Tổ chức, 2 bảng | departments, department_users | Cả 2, chức năng cơ bản |
| Danh mục, 5 bảng | equipment_categories, devices, units, providers, provider_categories | 4 bảng đầu phục vụ tra cứu/seed; provider_categories sau MVP |
| Thiết bị, 4 bảng | projects, equipments, equipment_users, equipment_transfers | equipments, equipment_users; projects là phụ thuộc FK cần quyết định; transfers sau MVP |
| Bảo dưỡng, 6 bảng | warranties, maintenances, maintenance_logs, repair_requests, repairs, equipment_inspections | repair_requests, repairs; 4 bảng còn lại sau MVP |
| Tài sản, 3 bảng | procurement_requests, inventories, liquidations | Sau MVP |
| Kho, 3 bảng | supply_categories, supplies_inventory, supply_allocations | Sau MVP |

Tổng 30 bảng nguồn thuộc phạm vi đích. Tập con đợt đầu có 15 bảng nghiệp vụ, hoặc 17 khi tính hai bảng phiên. Không cam kết chỉ 17 bảng triển khai; cũng không tự giới hạn đúng 30 nếu nghiệp vụ cần bảng chi tiết kiểm kê/ledger. Q-10 cần chốt các bổ sung, không còn câu hỏi có làm đủ phạm vi hay không.

## Quan hệ lõi từ nguồn

- `devices.category_id → equipment_categories.id`.
- `equipments.department_id → departments.id` và `equipments.device_id → devices.id` bắt buộc.
- `equipments.unit_id/provider_id/project_id` tham chiếu `units/providers/projects`, có thể để trống theo nguồn.
- `equipment_users` liên kết `equipments` với `users`.
- `repair_requests` liên kết người báo với thiết bị; `repairs` có cả `equipment_id` và `repair_request_id` tùy chọn.
- `department_users` xác định nhân sự ở khoa theo ngày nhưng khóa nguồn chưa thể hiện nhiều đợt quay lại cùng khoa.
- Vai trò/quyền qua `user_roles` và `role_permissions`; refresh token có liên kết người dùng và thiết bị đăng nhập.

## Vấn đề và cách xử lý đề xuất

| Mã | Quan sát có căn cứ trong nguồn | Ảnh hưởng | Đề xuất cần review |
|---|---|---|---|
| D-01 | Tên file `csdl_V1.docx`, nội dung ghi 2.0 | Không rõ baseline đã duyệt | Giữ nguyên nguồn, ghi phiên bản thực đọc; xin bản chính thức Q-10 |
| D-02 | AUTO_INCREMENT, DATETIME, BIT(1) và ví dụ 0/1 | Không thể sao chép nguyên cú pháp thành PostgreSQL | Identity cho PK; chọn timestamp/timestamptz theo ý nghĩa; boolean cho cờ, giữ DATE cho ngày thuần |
| D-03 | `equipments.project_id` là FK dù projects nằm ngoài MVP | DDL có FK vẫn cần bảng đích, kể cả mọi giá trị NULL | Giữ bảng projects tối thiểu hoặc chốt điều chỉnh schema MVP; không tự xóa trường nguồn |
| D-04 | `repairs` có cả equipment_id và repair_request_id, chưa có ràng buộc cùng thiết bị | Có thể gắn phiếu với yêu cầu của thiết bị khác | Validation nghiệp vụ và ràng buộc DB phù hợp; quyết định có cho sửa không qua yêu cầu và 1–n hay 1–1 |
| D-05 | `repairs` chưa có kết quả/phân công kỹ thuật viên/trạng thái phiếu; request chỉ có 3 trạng thái ví dụ | Luồng hoàn tất/không sửa được/người xử lý chưa được biểu diễn đủ | Chốt Q-07; đề xuất bổ sung trường hoặc lịch sử xử lý, không tự coi đã có |
| D-06 | `department_users` khóa (department_id,user_id) kèm started_on/ended_on | Không lưu được nhiều đợt công tác cùng khoa nếu chỉ một dòng | Chọn khóa định danh hoặc khóa có ngày bắt đầu; kiểm tra ended_on ≥ started_on và quy tắc chồng lấn |
| D-07 | `equipment_users` khóa (equipment_id,user_id), relation_type tùy chọn | Một người không thể có nhiều loại quan hệ cùng thiết bị; chưa giới hạn phụ trách chính | Chốt một/nhiều vai trò và số người chính; kiểm tra ràng buộc sau Q-11 |
| D-08 | `replaced_by_token_id` ghi INT NULL, chưa ghi FK tự tham chiếu; các FK không tự bảo đảm cùng user/device | Có thể sai chuỗi rotation hoặc chủ thể phiên | FK và kiểm tra cùng chủ thể/thiết bị, rotation nguyên tử, xử lý reuse theo auth đã chọn |
| D-09 | `inventories` chỉ có đợt/ngày/trạng thái, không có bảng chi tiết thiết bị | Chưa biểu diễn kiểm kê từng tài sản và chênh lệch | Nếu chọn kiểm kê, thiết kế inventory_items hoặc tương đương với kết quả/tình trạng/ghi chú |
| D-10 | Kho có tồn và cấp phát, chưa có nguồn nhập/ledger; supply_category_id của tồn chưa ghi UNIQUE | Chưa xác định một dòng tồn hay nhiều kho, khó đối chiếu nhập–xuất | Chốt kho và lịch sử giao dịch; bổ sung nhập/ledger; khóa/giao dịch chống tồn âm |
| D-11 | `equipment_transfers` có nguồn/đích/trạng thái, chưa có người duyệt/thời điểm duyệt | Không rõ chuyển khoa lúc nào, ai duyệt, lịch sử có đủ không | Nếu chọn phân hệ, bổ sung quy trình duyệt và cập nhật khoa trong giao dịch |
| D-12 | Status/priority/risk dùng VARCHAR và danh sách ví dụ; nhiều trường cho NULL | Chưa có tập giá trị hoặc chuyển trạng thái được xác nhận | Chốt trạng thái, CHECK/enum và transition; ví dụ LOAI_A–D không tự thành quy tắc pháp lý |
| D-13 | Tiền/ngày/chu kỳ chưa ghi CHECK | Có thể tiền âm, ngày sai, chu kỳ không dương | CHECK cho điều kiện nội bộ hàng; quy tắc liên bảng tại giao dịch/validation phù hợp |
| D-14 | `users.updated_at` chỉ DEFAULT CURRENT_TIMESTAMP | Không chứng minh tự đổi khi UPDATE | Chọn ứng dụng hoặc trigger làm nguồn cập nhật; thống nhất UTC cho thời điểm |
| D-15 | Nguồn chưa nêu đầy đủ index, ON DELETE/UPDATE hoặc audit lịch sử | Xóa dữ liệu tham chiếu/rò mất lịch sử; truy vấn lớn khó đánh giá | Index theo FK/truy vấn, RESTRICT phù hợp; audit nếu chốt yêu cầu; không xóa cứng tài sản có lịch sử |
| D-16 | Email/username UNIQUE nhưng chưa rõ phân biệt hoa thường; nhiều trường tùy chọn chưa nêu phạm vi dữ liệu | Quy tắc nhập và tính duy nhất có thể lệch UI/DB | Chốt chuẩn hóa, độ dài, case sensitivity, thông tin thực sự cần thu thập |

D-03/D-04/D-05/D-08 phải được xử lý trước DDL hoặc API tương ứng. D-09–D-11 thuộc các đợt sau nhưng đã nằm trong phạm vi đích đầy đủ theo quyết định 18/10, không còn là phần mở rộng tùy chọn.

## Chuyển sang PostgreSQL

Đây là đề xuất mapping, không phải migration đã viết:

| Kiểu/ý nghĩa nguồn | Đề xuất PostgreSQL | Lưu ý |
|---|---|---|
| INT AUTO_INCREMENT | integer GENERATED ... AS IDENTITY | Chọn BY DEFAULT/ALWAYS cùng chiến lược seed và JPA |
| BIT(1) dùng như cờ | boolean, mặc định true/false phù hợp | Không mặc định dùng kiểu bit để thể hiện cờ nghiệp vụ |
| DATETIME thời điểm token/request/repair | timestamptz nếu lưu thời điểm tuyệt đối | Lưu/trao đổi UTC, hiển thị theo Asia/Bangkok khi cần |
| DATE của kỳ bảo trì/bảo hành | date | Không đổi mọi ngày thành timestamp |
| DECIMAL(15,2) | numeric(15,2) | Java BigDecimal; tiền không âm; xác nhận tiền tệ/làm tròn Q-12 |
| VARCHAR và UNIQUE | varchar/text với độ dài/constraint theo spec | Chốt chuẩn hóa trước khi dùng uniqueness |

PostgreSQL có kiểu boolean riêng, numeric cho số thập phân chính xác và identity cho cột số được sinh. Nguồn tham khảo chính thức: [Boolean](https://www.postgresql.org/docs/current/datatype-boolean.html), [Numeric Types](https://www.postgresql.org/docs/current/datatype-numeric.html). Việc chọn timezone, CHECK và chiến lược khóa là đề xuất của thiết kế này.

## Đánh giá 3NF cần thực hiện

Liệt kê khóa ứng viên và phụ thuộc hàm của từng bảng. Kiểm tra bảng liên kết không chứa thuộc tính chỉ phụ thuộc một phần khóa; kiểm tra giá trị mô tả như tên nhóm/NCC không bị sao chép sang hồ sơ nếu nên tra qua FK. Xem xét có giữ giá trị lịch sử hay chỉ tham chiếu hiện tại trước khi loại dữ liệu tưởng là trùng.

Ví dụ cần quyết định: `present_value` có phải giá trị nhập thủ công hay được suy ra từ công thức khấu hao? Nguồn chưa có công thức nên chưa kết luận dư thừa hoặc tạo tính năng tự tính.

Sản phẩm tiếp theo: ERD, từ điển trường PostgreSQL đầy đủ với nullability/PK/FK/index/check/ý nghĩa/nguồn, quyết định thay đổi schema và thử migration trên DB sạch. Không ghi "đã đạt 3NF" trước khi có phần đánh giá này.

V8 bổ sung cặp device_id và requested_quantity vào procurement_requests. Cả hai cùng trống với đề xuất tự do hoặc cùng có giá trị với đề xuất theo loại máy. Số lượng là số nguyên dương. Dự toán là tổng tiền của cả phiếu.

V9 tạo view equipment_operations để đọc trạng thái tạm ngừng theo việc kiểm định đang mở. Trạng thái gốc trong equipments được giữ lại. Bảng repairs bổ sung next_step, follow_up_date trên từng lần sửa. Ràng buộc trạng thái repair_requests mở rộng cho ba trạng thái chờ và kết luận không thể sửa. Không ghi đè hồ sơ cũ.

## V10 · Giao nhận và đối chiếu

Bảng equipment_commissioning theo dõi nghiệm thu theo máy, equipment_usage lưu giờ theo máy và ngày. repairs.cost_department_id ghi khoa khi ghi kết quả sửa. stock_lots giữ thông tin khóa lô, stock_recall_responses lưu đối chiếu theo dòng cấp. inventory_resolutions tham chiếu từng dòng kiểm kê. Không tạo nghiệm thu hồi tố, không tự gán khoa cho chi phí cũ và không ghi đè sổ kho.

## V11

Mua sắm và thanh lý lưu riêng appraised_by_user_id, appraised_at và appraisal_note. Phiếu đã xử lý giữ lịch sử. Chỉ mục duy nhất của phiếu thanh lý đang chờ bao gồm cả hai bước. Không tạo thêm bảng.
