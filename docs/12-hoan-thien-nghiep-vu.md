# Bổ sung nghiệp vụ cho bản đồ án 0.2

**Cập nhật tiếp theo:** người dùng đã yêu cầu làm Gateway, hiện có [module và thiết kế Gateway](13-api-gateway.md). Các đoạn ghi “Gateway hoãn” trong bản 0.2 bên dưới là lịch sử trước yêu cầu tiếp theo. Kết quả Gateway và CORS mới được ghi riêng tại [kiểm chứng Gateway](testing/gateway.md).

Cập nhật 01/11/2026 theo yêu cầu tiếp tục lập trình các phần còn lại. Phạm vi đích vẫn là 7 phân hệ và 30 bảng nguồn. Những lựa chọn dưới đây là **mặc định triển khai để nhóm chạy và review**, không phải xác nhận của giảng viên hoặc bệnh viện. API Gateway tiếp tục hoãn theo Q-04.

## Phần đã bổ sung

| Phân hệ | Giao diện và API |
|---|---|
| Người dùng, phân quyền | Tạo/khóa tài khoản, đổi vai trò, tạo vai trò và chọn quyền; hồ sơ cá nhân, đổi mật khẩu, xem/thu hồi phiên của chính mình |
| Tổ chức, khoa phòng | Thêm/sửa khoa, khoa cấp trên và trưởng khoa; thêm/kết thúc thời kỳ công tác; chặn cơ cấu tạo vòng lặp |
| Danh mục | Thêm/sửa nhóm thiết bị, chủng loại, đơn vị, nhà cung cấp, nhóm NCC phục vụ, dự án/gói thầu và loại vật tư |
| Thiết bị, điều chuyển | Giữ hồ sơ và sửa chữa đợt 1; bổ sung dự án/giá trị/mã tra cứu, phân công/kết thúc người phụ trách; lập/duyệt/từ chối/hủy điều chuyển |
| Kỹ thuật | Hồ sơ bảo hành; kế hoạch/chu kỳ và nhật ký bảo trì; ghi nối tiếp kết quả kiểm định; lịch đến hạn/quá hạn trong 30 ngày |
| Tài sản | Đề xuất/duyệt/từ chối/hủy mua sắm; mở kiểm kê, đối chiếu từng thiết bị rồi đóng đợt; lập và duyệt thanh lý |
| Kho | Tồn, ngưỡng tối thiểu, nhập kho, cấp phát cho khoa hoặc thiết bị, sổ giao dịch và chống ghi lặp cùng mã giao dịch |

Màn hình nằm trong `frontend/src/features/workspace`, cấu hình theo nghiệp vụ trong `schema.ts`. HTTP và token tiếp tục dùng client tập trung, giữ token trong bộ nhớ. API mới nằm ở các package `care`, `asset`, `stock`, `catalog` và `identity/Administration*`. Không nâng phiên bản thư viện hoặc thêm dịch vụ hạ tầng.

Các mẫu request và quy tắc gửi version/ID được ghi trong [hợp đồng lệnh 0.2](api/contracts-0.2.md); [OpenAPI](api/openapi.yaml) được xuất lại từ JAR đang chạy.

## Mặc định triển khai bổ sung

| Mã | Quy tắc đang dùng | Câu hỏi chưa đóng |
|---|---|---|
| IMPL-13 | Admin và quản lý có `ASSET_MANAGE`, `STOCK_MANAGE`; kỹ thuật viên có `CARE_WRITE`, `STOCK_READ`; nhân viên khoa có `PROCUREMENT_REQUEST`. Quyền được bổ sung một lần khi nâng DB, không khôi phục lại mỗi lần boot | Q-05: cần review ma trận quyền thực tế và vai trò kho riêng |
| IMPL-14 | Mua sắm/điều chuyển/thanh lý bắt đầu `CHO_DUYET`, kết thúc `DA_DUYET`, `TU_CHOI` hoặc `DA_HUY`. Quản lý không duyệt phiếu do chính mình lập; ADMIN được ngoại lệ cho demo. Người lập có thể hủy phiếu còn chờ; từ chối/hủy bắt buộc có lý do | Q-16: số cấp duyệt, tách nhiệm vụ và tiếp nhận mua sắm thực tế |
| IMPL-15 | Duyệt điều chuyển đồng thời đổi khoa, tăng version và kết thúc phân công thiết bị hiện tại. Chặn thiết bị đã thanh lý, sửa chữa chưa kết thúc, khoa nguồn đã đổi, ngày chuyển chưa đến hoặc đang chờ thanh lý. Hủy/từ chối không thay khoa | Q-11/Q-16: người phụ trách mới và quy trình bàn giao |
| IMPL-16 | Duyệt thanh lý đồng thời đặt trạng thái `DA_THANH_LY`, giá trị hiện tại bằng 0 và kết thúc phân công; giữ tài sản cùng lịch sử và khóa chỉnh sửa hồ sơ đã thanh lý. Chặn khi còn sửa chữa hoặc điều chuyển chờ. Không thực hiện trước ngày ghi trong phiếu | Q-12/Q-16: kế toán và thẩm quyền thanh lý |
| IMPL-17 | Mở kiểm kê chụp danh sách thiết bị chưa thanh lý của khoa hoặc toàn đơn vị. Từng dòng giữ khoa/trạng thái trên sổ, kết quả thực tế, người và giờ kiểm. Không tự sửa hồ sơ thiết bị theo kết quả kiểm kê. Chỉ đóng khi đã ghi đủ; sau khi đóng không sửa kết quả | Q-16: mở lại đợt, xử lý chênh lệch, phạm vi bắt buộc |
| IMPL-18 | Bảo trì theo tháng từ 1–120 hoặc một lần nếu bỏ trống chu kỳ. Kỳ đầu là ngày bắt đầu; kỳ sau tính từ lần thực hiện cuối. Nhật ký lấy người thực hiện từ tài khoản, không nhận ID tự khai; không ghi trước ngày kế hoạch hoặc ở tương lai | Q-16: chu kỳ theo chủng loại và điều kiện bảo trì thực tế |
| IMPL-19 | Kết quả kiểm định lưu nối tiếp, không có API sửa lịch sử. Lịch cần theo dõi lấy bản kiểm định gần nhất theo ngày/ID. Màn hình hiển thị tối đa 100 mốc gần nhất, không gửi email/SMS; kết quả kiểm định không tự suy diễn thành quy tắc vận hành pháp lý | Q-16: chuẩn kiểm định, hiệu chuẩn và xử lý không đạt |
| IMPL-20 | Kho tập trung, một số dư/loại vật tư. Nhập/cấp phát là bút toán không sửa/xóa, có mã yêu cầu, người thực hiện và số dư sau giao dịch. Cấp phát chọn đúng một khoa hoặc một thiết bị. Khóa dòng số dư và giao dịch nguyên tử chống âm tồn; gửi lại cùng mã và cùng nội dung trả giao dịch cũ; đổi nội dung cùng mã trả 409 | Q-16: nhiều kho, trả hàng, kiểm kê kho, điều chỉnh và quy tắc đơn vị |
| IMPL-21 | Chỉ ADMIN quản trị vai trò/quyền. ADMIN là vai trò bảo vệ, không sửa bộ quyền qua API. Luôn giữ ít nhất một ADMIN hoạt động. Đổi mật khẩu kiểm tra mật khẩu cũ và thu hồi các phiên khác; danh sách phiên không trả hash/token và chỉ chủ tài khoản được xem/thu hồi | Q-05/Q-09: quy trình cấp quyền chính thức, reset mật khẩu quản trị |
| IMPL-22 | Các cập nhật danh mục/khoa/nhật ký bảo trì/phiếu duyệt dùng version và trả 409 khi cũ. Phân công trùng đang hoạt động trả 409; có thể kết thúc rồi phân công lại; sự kiện được lưu để giữ truy vết | Q-10/Q-11: phạm vi timeline nhân sự chi tiết |

Các ID BR/FR/US/UC/TC hiện có được giữ nguyên. Các màn hình này triển khai FR-02–04, FR-07 và FR-12–28; không coi các Q trên đã được trả lời bằng việc có mã chạy.

## Thay đổi dữ liệu và nâng phiên bản

`V3__complete_domain_workflows.sql` giữ 30 bảng nguồn, thêm `inventory_items`, `stock_movements`, `operation_events`, các trường version và người quyết định. Tổng cộng 33 bảng nghiệp vụ, cộng bảng lịch sử Flyway. Không sửa V1/V2, không reset/xóa tài sản hoặc lịch sử online.

Số dư kho cũ dương được ghi một bút toán `OPENING` để ledger có điểm bắt đầu. Nếu DB cũ có nhiều dòng tồn cho cùng loại vật tư, UNIQUE mới sẽ chặn nâng cấp để review dữ liệu; migration không tự xóa/gộp dòng cũ. Các CHECK nghiệp vụ mới trên bảng nguồn dùng NOT VALID để giữ dữ liệu lịch sử chưa chuẩn hóa và vẫn kiểm soát bản ghi mới. Các CHECK chưa validate toàn bộ phải được review trước nghiệm thu dữ liệu thật.

Khóa cập nhật tuân theo thứ tự thiết bị → phiếu hoặc kho. Kiểm kê khóa đợt rồi dòng kiểm; quản trị vai trò và cơ cấu có khóa giao dịch chung để chặn quyết định cạnh tranh. Mọi câu SQL nhận giá trị qua tham số; tên bảng/cột chỉ từ danh sách cố định phía server.

## Chạy và thử

1. Bản local hiện có vẫn dùng các script Windows, dữ liệu và secret trong `.env.local` bị Git bỏ qua.
2. `scripts/build-deployment.ps1`: build frontend, kiểm thử PostgreSQL riêng, đóng gói JAR chung UI/API.
3. Dùng admin chuẩn bị khoa, danh mục và vật tư. Với kho, tạo loại vật tư trước rồi nhập kho để có tồn.
4. Dùng staff thử đề xuất mua sắm của khoa; dùng manager/admin xử lý phiếu. Manager tự lập phiếu thì cần người khác duyệt, hoặc dùng ADMIN ngoại lệ demo.
5. Mở kiểm kê khoa nhỏ, ghi từng dòng rồi đóng. Mở bản ghi chi tiết để xem lịch sử quyết định.
6. Dùng technician lập/ghi bảo trì và kiểm định. Bảo hành/bảo trì/kiểm định đều chọn thiết bị từ API, không gõ ID.

Xem bằng chứng và phạm vi chạy thật ở [kiểm thử 0.2](testing/nghiep-vu-0.2.md). Các E2E mới chỉ cho phép localhost và tạo bản ghi `UI-E2E-*`, không dùng Neon.

## CI và đưa lên online

Đã thêm `.github/workflows/verify.yml` cho frontend test/build và Maven verify trên PostgreSQL tạm; chưa chạy trên GitHub trong phiên này. Cấu hình đối chiếu [checkout](https://github.com/actions/checkout/tree/v7), [setup-java](https://github.com/actions/setup-java/tree/v6), [setup-node](https://github.com/actions/setup-node/tree/v7). CI không dùng secret/DB demo và không deploy. E2E Edge chạy local riêng, chưa nằm trong job CI.

Bản online cũ đã được người dùng xác nhận sử dụng được. Phiên 01/11 chỉ kiểm tra bản mới ở local, chưa commit/push hoặc deploy. Khi nhóm review xong: sao lưu Neon, commit đúng các tệp mã/tài liệu, push và để Render build. Flyway tự áp dụng V3; không chạy lại SQL nguồn và không reset DB. Giữ các Environment Variables và link Render hiện tại. Nếu Flyway báo dữ liệu cũ không thỏa ràng buộc, dừng nâng cấp để review, không xóa DB hoặc sửa migration đã áp dụng.

## Việc vẫn cần làm ngoài mã nghiệp vụ

- Review độc lập của thành viên nhóm/giảng viên đối với Q-05/Q-07/Q-09/Q-10/Q-11/Q-12/Q-16 và các mặc định IMPL.
- Gateway tiếp tục hoãn; chưa đo p95/tải/coverage hoặc kiểm thử vận hành bệnh viện, không cam kết NFR định lượng.
- Bộ báo cáo/slide cũ chưa được tự động sửa theo phiên mã này. DFD/UML/ERD và checklist môn học cần review, không suy ra đã đạt từ việc có màn hình.
- Chưa có gửi email, mobile hoặc tích hợp ngoài phạm vi đã chọn. Chưa coi phần mềm là hệ thống vận hành bệnh viện.
