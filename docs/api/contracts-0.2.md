# Lệnh nghiệp vụ bổ sung 0.2

## Bổ sung ngày 02/12/2026

Phiếu nhập kho theo lô bổ sung cặp `lotNumber` và `expiryDate` (YYYY-MM-DD). API cấp phát giữ cùng requestKey khi gửi lại. Backend tự phân bổ theo hạn dùng và ghi giao dịch cùng các dòng lô trong một transaction. `GET /stock/lots` và `GET /stock/lot-trace` có phân trang và tìm kiếm bằng q theo số lô, mã hoặc tên vật tư. Số lượng có thể cấp trong danh sách tồn là availableQuantity.

- Sau khi ghi kết quả phục hồi, gửi `POST /repair-requests/{id}/review` với `version`, `result` (DAT hoặc KHONG_DAT) và `note`. Khi nghiệm thu đạt, khoa nhận gửi `POST /repair-requests/{id}/receive` với `version`. Mỗi lệnh trả phiếu đã cập nhật.
- `GET /care/corrective-actions` hỗ trợ phân trang và lọc equipmentId. Người phụ trách gửi `POST /care/corrective-actions/{id}/claim` với version và dueDate, sau khi kiểm tra lại đạt thì gửi `POST /care/corrective-actions/{id}/resolve` với version và resolutionNote. Hai lệnh trả HTTP 204.
- Phiếu điều chuyển được duyệt chuyển sang CHO_NHAN. Nhân viên khoa đích gửi `POST /assets/transfers/{id}/receive` hoặc `POST /assets/transfers/{id}/decline-receipt` với version. Trường note bắt buộc khi từ chối. Các phiếu DA_DUYET của phiên bản cũ đã hoàn tất theo luồng cũ.

Base URL `/api/v1`; JSON camelCase, ngày `YYYY-MM-DD`, thời điểm ISO 8601. Bearer vẫn qua header, không qua cookie. `openapi.yaml` được xuất từ ứng dụng, các request linh hoạt theo `kind` dùng schema Map; các ví dụ dưới giúp đọc đúng trường được service nhận. Bỏ trường tùy chọn hoặc gửi null, không dùng ID=0.

ID trong ví dụ chỉ minh họa: lấy ID thực tế từ API danh mục/khoa/thiết bị, không mặc định dùng seed. Version luôn lấy từ bản ghi vừa đọc; số 0 chỉ minh họa bản ghi mới. Actor do server xác định, không truyền `requestedByUserId`, `performedByUserId` hoặc `decidedByUserId`.

## Bảo hành, bảo trì, kiểm định

`GET /care/{warranties|maintenances|inspections}`: `page`, `size` và `equipmentId` tùy chọn. `POST` tạo; `PUT /{id}` cho bảo hành/kế hoạch, kèm version và equipmentId đang có; không đổi thiết bị của hồ sơ. Kiểm định chỉ ghi nối tiếp.

```json
{"equipmentId":1,"providerId":2,"startDate":"2026-11-01","endDate":"2027-11-01","warrantyTerms":"Bảo hành theo hồ sơ nhà cung cấp"}
```

```json
{"equipmentId":1,"title":"Kiểm tra định kỳ","startDate":"2026-11-01","frequencyMonths":6,"providerId":2}
```

`POST /care/maintenances/{id}/logs`:

```json
{"version":0,"performedDate":"2026-11-01","resultStatus":"DAT","notes":"Đã kiểm tra và ghi kết quả"}
```

`GET /care/maintenance-logs` phân trang, có thể lọc equipmentId. `POST /care/inspections`:

```json
{"equipmentId":1,"inspectionDate":"2026-11-01","nextInspectionDate":"2027-11-01","inspectionBody":"Đơn vị demo","certificateNumber":"DEMO-001","result":"DAT"}
```

Kết quả `DAT|KHONG_DAT`. `GET /care/due` trả danh sách mốc có ngày đến hạn không sau 30 ngày nữa, gồm cả quá hạn. Danh sách vẫn tuân thủ phạm vi thiết bị.

## Phiếu tài sản

`GET /assets/{procurements|transfers|liquidations|inventories}` phân trang; `GET /{kind}/{id}` chi tiết. `POST /assets/procurements`:

```json
{"departmentId":1,"title":"Đề xuất thiết bị demo","estimatedCost":1000000}
```

`POST /assets/transfers` (equipmentVersion lấy từ hồ sơ thiết bị):

```json
{"equipmentId":1,"equipmentVersion":0,"toDepartmentId":2,"transferDate":"2026-11-01","reason":"Điều chuyển theo phân công demo"}
```

`POST /assets/liquidations`:

```json
{"equipmentId":1,"equipmentVersion":0,"liquidationDate":"2026-11-01","reason":"Kết thúc sử dụng demo","recoveredAmount":100000}
```

`POST /assets/{kind}/{id}/{approve|reject|cancel}` cho ba loại phiếu trên:

```json
{"version":0,"note":"Nội dung quyết định"}
```

Từ chối/hủy bắt buộc note. Người lập không thể thẩm định hoặc quyết định. Với mua sắm và thanh lý, quản lý khác người lập gửi appraise hoặc decline kèm version và note. Ban giám đốc chỉ được approve hoặc reject sau khi thẩm định đạt. `GET /assets/{kind}/{id}/events` trả lịch sử trong phạm vi có quyền đọc phiếu. Quy tắc trạng thái và tác động xem IMPL-14–17.

## Kiểm kê

`POST /assets/inventories`:

```json
{"title":"Kiểm kê khoa demo","departmentId":1,"startDate":"2026-11-01"}
```

Bỏ departmentId để chụp toàn bộ thiết bị chưa thanh lý. `GET /assets/inventories/{id}/items?page=0&size=20`. `PUT /assets/inventories/{id}/items/{itemId}`:

```json
{"version":0,"present":true,"actualDepartmentId":1,"actualStatus":"DANG_SU_DUNG","notes":"Đối chiếu hồ sơ và hiện vật"}
```

Không tìm thấy: `present=false`, bỏ actualDepartmentId/actualStatus, bắt buộc notes. Ghi kết quả làm tăng version của dòng và cả đợt; cần đọc lại đợt trước `POST /assets/inventories/{id}/close` với `{"version":...}`. Chỉ đóng khi đã kiểm đủ, không sửa sau đóng. Không tự ghi đè khoa/trạng thái tài sản theo kết quả kiểm kê.

## Kho

`GET /stock/{balances|movements|allocations}` phân trang. `POST /stock/receipt`:

```json
{"supplyCategoryId":1,"quantity":10,"providerId":2,"reference":"Chứng từ nhập demo","requestKey":"uuid-do-client-tao"}
```

`POST /stock/allocate`:

```json
{"supplyCategoryId":1,"quantity":3,"departmentId":1,"reference":"Cấp phát demo","requestKey":"uuid-khac"}
```

Hoặc chỉ gửi equipmentId thay departmentId; không gửi cả hai. Nhập kho không nhận đích cấp phát, cấp phát không nhận providerId. Cùng requestKey và nội dung được trả kết quả cũ; đổi nội dung/actor cùng key trả 409. Thiếu tồn trả 409, không lưu dở dang phiếu hoặc giảm tồn. `PUT /stock/balances/{supplyCategoryId}/threshold` với `version` của dòng tồn và `minRequiredQuantity` không âm.

## Danh mục và quản trị

`GET/POST /administration/catalogs/{categories|device-types|units|providers|projects|supply-categories}`, `PUT /{id}` kèm version. Các trường được liệt kê trong `frontend/src/features/workspace/schema.ts`, kiểm tra phía server tại `catalog/CatalogService`. `PUT /administration/catalogs/providers/{id}/categories` nhận `version`, `categoryIds` (danh sách ID nhóm); GET cùng đường dẫn để đọc lại.

`GET /administration/accounts` và `/administration/people` có `q/page/size`. Tạo tài khoản qua `POST /users` như đợt 1. ADMIN gán vai trò bằng `PUT /administration/accounts/{id}/roles` với `roleIds`. `GET/POST /administration/roles`, `GET /administration/permissions`; sửa vai trò `PUT /administration/roles/{id}` với name giữ nguyên, description, permissionIds, version. Danh mục quyền được server định nghĩa, không tạo quyền tự do không có logic xử lý.

`GET/PUT /administration/profile`: displayName, email, phone, address. `PUT /administration/password`: currentPassword và newPassword, tối thiểu 12 và tối đa 72 byte UTF-8; thu hồi phiên khác. `GET /administration/sessions`, `DELETE /administration/sessions/{id}` chỉ cho chủ tài khoản, không trả token/hash.

`PUT /administration/accounts/{id}/password` dành riêng cho ADMIN có quyền USER_MANAGE, nhận `newPassword` từ 12 ký tự và tối đa 72 byte UTF-8. Trả 204 khi thành công và thu hồi toàn bộ access/refresh session của tài khoản đích, kể cả khi quản trị viên đặt lại mật khẩu của mình. Thao tác lưu sự kiện PASSWORD_RESET, giữ vai trò và trạng thái khóa của tài khoản. Mật khẩu và token không được ghi vào log hoặc sự kiện.

`GET/POST /departments`, `PUT /departments/{id}` bổ sung parentDepartmentId, managerUserId và version. `GET/POST /departments/{id}/members`; thêm userId, startedOn. `PUT /departments/{id}/members/{memberId}/end` nhận endedOn (ngày cuối vẫn thuộc phạm vi). `GET/POST /equipments/{id}/assignees`, `DELETE /equipments/{id}/assignees/{userId}` để kết thúc phân công, không xóa lịch sử sự kiện.

Lỗi: 400 dữ liệu sai; 401 phiên hết/không hợp lệ; 403 thiếu quyền; 404 ngoài phạm vi/không tìm thấy; 409 trùng, stale version hoặc sai trạng thái. Sau 409 cần tải lại dữ liệu và kiểm tra trước khi gửi lại, không tự tăng version để ép lưu.

Mua sắm (04/12/2026). POST /assets/procurements nhận thêm deviceId và requestedQuantity theo cặp tùy chọn. GET /assets/procurements/overview trả departments cho toàn phạm vi quyền và tickets theo departmentId, noWorking, page, size. Quản lý xem CHO_THAM_DINH, Ban giám đốc xem CHO_DUYET. Khi thiếu loại thiết bị, working và unavailable là null. Duyệt và từ chối dùng các lệnh có version hiện hành.

## Thay đổi đợt 1

- GET `/care/due?page=0&size=20` trả PageResult với timing (QUA_HAN, HOM_NAY, SAP_DEN). kind tùy chọn BAO_HANH, BAO_TRI, KIEM_DINH. period nhận all, overdue, today, next7, next30. Gọi không tham số giữ dạng mảng cũ.
- GET `/equipments` hỗ trợ lọc TAM_NGUNG. Trường suspended được bổ sung vào dữ liệu biểu đồ và đối chiếu phiếu mua theo loại.
- POST `/repair-requests/{id}/complete` với CHUA_PHUC_HOI nhận nextStep (CHO_LINH_KIEN, CHO_DON_VI_NGOAI, CHO_TIEP_TUC kèm followUpDate hoặc KHONG_THE_SUA không hẹn). Client cũ không gửi nextStep chuyển CHO_TIEP_TUC. Dùng lại POST `/repair-requests/{id}/accept` để bắt đầu lần sửa tiếp.

## Đợt 2 · Đường dẫn dưới /api/v1

| Phương thức và đường dẫn | Nội dung |
|---|---|
| GET /equipments/{id}/lifecycle | Thông tin nghiệm thu nếu có, quan hệ thành viên khoa và nhật ký máy |
| POST /equipments/{id}/commissioning/accept | version, reference, note, documentsChecked, trialPassed, inspectionRequired |
| POST /equipments/{id}/commissioning/return | version, reference, note |
| POST /equipments/{id}/commissioning/receive | version, note |
| POST /equipments/{id}/usage | version, usedOn, plannedHours, usedHours |
| GET /equipments/performance?days=30 | Kỳ 7, 30, 90, 365 ngày, mặc định 30. Tổng hợp theo khoa và thiết bị |
| POST /stock/lots/{id}/recall | reference, reason |
| POST /stock/lot-trace/{id}/reconcile | returned, note theo dòng phân bổ lô |
| POST /assets/inventories/{id}/items/{item}/resolve | version, outcome, reference, note |

## V11

GET /administration/overview cho ADMIN trả số tài khoản, số tài khoản hoạt động, vai trò và 15 sự kiện mới nhất. POST /assets/{procurements|liquidations}/{id}/{appraise|decline} cần quyền ASSET_MANAGE của quản lý. Các lệnh approve và reject cho hai loại phiếu này cần DIRECTOR và ASSET_DECIDE. Máy chủ lấy người xử lý từ phiên. Truy vấn performance và tổng quan mua sắm mở cho Ban giám đốc.
