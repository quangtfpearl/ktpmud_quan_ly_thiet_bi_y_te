# Phạm vi đầy đủ và đợt triển khai đầu tiên

Ngày 18/10/2026, người dùng chọn **làm đủ theo hai file nguồn**, thay cho phương án chỉ làm MVP hẹp. Phạm vi toàn dự án gồm 7 phân hệ và mô hình 30 bảng của SRC-02, cùng các sản phẩm môn học trong SRC-01. Chưa có bằng chứng mọi chức năng phải chạy trước mốc nộp Word tối 19/10; không biến mốc báo cáo thành cam kết hoàn thành phần mềm.

Giữ tên file để bảo toàn liên kết. Từ lần cập nhật này, “MVP/đợt đầu” chỉ là thứ tự triển khai để có demo; các chức năng ở đợt tiếp theo vẫn thuộc phạm vi phải thực hiện. Quy tắc quyền, trạng thái, schema cần bổ sung và công nghệ chi tiết vẫn là đề xuất chờ xác nhận.

## Mục tiêu demo

Nhóm trình diễn được một quy trình khép kín: quản trị viên chuẩn bị tài khoản và danh mục; cán bộ quản lý ghi nhận thiết bị; nhân viên khoa tìm thiết bị và báo hỏng; kỹ thuật viên tiếp nhận, cập nhật sửa chữa và kết thúc xử lý; người có quyền xem lại hồ sơ cùng lịch sử sửa chữa.

Vấn đề nghiệp vụ dự kiến là khó theo dõi thiết bị, người phụ trách và tiến độ xử lý sự cố. Đây là giả thuyết cần khảo sát, không phải kết luận đã phỏng vấn bệnh viện.

## Thứ tự thực hiện trong phạm vi đầy đủ

| Nhóm chức năng | Đợt demo đầu tiên | Các đợt tiếp theo trong phạm vi đầy đủ |
|---|---|---|
| Tài khoản/quyền | Đăng nhập, đăng xuất, khóa tài khoản, cấp tài khoản, gán vai trò; kiểm tra quyền tại API | Quản lý vai trò/quyền, thiết bị đăng nhập và vòng đời refresh token theo thiết kế đã chốt |
| Khoa phòng | Tạo/cập nhật/danh sách khoa, gán người vào khoa | Cơ cấu nhiều tầng và lịch sử nhiều đợt công tác đầy đủ |
| Danh mục | Tra cứu nhóm thiết bị, chủng loại, đơn vị tính, nhà cung cấp từ dữ liệu demo đã chuẩn bị | Màn hình CRUD từng danh mục, quản lý lĩnh vực NCC, các bộ danh mục mở rộng |
| Thiết bị | Thêm/sửa/xem, tìm theo mã/tên, lọc khoa/trạng thái, phân trang, gán người phụ trách | QR để quét thực tế, khấu hao tự động, hồ sơ đính kèm, xuất/import hàng loạt |
| Sự cố/sửa chữa | Tạo yêu cầu, tiếp nhận, ghi chi phí/nội dung/thời gian và kết quả xử lý | Báo giá/duyệt chi phí nhiều cấp, SLA, lịch kỹ thuật viên |
| Bảo hành/bảo trì/kiểm định | Để sau MVP cơ sở | Ưu tiên tiếp theo: kế hoạch và nhật ký bảo trì; sau đó bảo hành/kiểm định |
| Điều chuyển | Để sau MVP cơ sở | Phiếu duyệt và cập nhật khoa quản lý một cách nhất quán |
| Mua sắm/kiểm kê/thanh lý | Để sau MVP cơ sở | Cần làm rõ quy trình duyệt và bổ sung chi tiết kiểm kê |
| Kho vật tư | Để sau MVP cơ sở | Nhập/xuất/tồn, cảnh báo, lịch sử giao dịch và chống cấp phát vượt tồn |

Trong nhóm thiết bị, hồ sơ đích phải mô tả cả trường mã QR, model/serial, mức rủi ro, giá trị và dự án mua sắm như nguồn. Quét QR thực tế, công thức khấu hao, import/export, nhắc việc tự động, tự đăng ký và email quên mật khẩu chưa có quy trình được xác nhận; không tự coi tất cả tiện ích này là bắt buộc từ tên trường.

Không tự bổ sung bệnh án, chẩn đoán, BHXH, thanh toán, AI chatbot hoặc tích hợp bên ngoài. Mobile/cache/message broker trong ví dụ môn học vẫn cần làm rõ Q-04; chưa tuyên bố được miễn. Các chức năng dự thảo bổ sung FR-12–FR-28 và US-13–US-29 nằm trong SRS/backlog/RTM.

## Vai trò và quyền dự thảo

SRC-02 có ví dụ `ADMIN`, `BS_CHUYEN_KHOA`, `KTV_THIET_BI` nhưng không định nghĩa ma trận quyền. Bốn vai trò dưới đây là nhóm trách nhiệm đề xuất; tên/mapping chính thức và phạm vi liên khoa thuộc Q-05.

| Hành động | Quản trị hệ thống | Cán bộ quản lý thiết bị | Nhân viên khoa | Kỹ thuật viên |
|---|---|---|---|---|
| Cấp/khóa tài khoản, gán vai trò | Có | Không | Không | Không |
| Quản lý khoa và chuẩn bị danh mục demo | Có | Có | Không | Không |
| Thêm/sửa hồ sơ thiết bị, gán phụ trách | Có | Có | Không | Không |
| Xem/tìm thiết bị và lịch sử sửa chữa | Toàn viện | Toàn viện | Khoa được phân công | Toàn viện |
| Báo sự cố | Có | Có | Thiết bị thuộc khoa được phân công | Có |
| Tiếp nhận và ghi kết quả sửa chữa | Có | Theo quyền cấp cụ thể | Không | Có |

Quyền đọc theo khoa phải được lọc ở backend; không dựa vào việc giao diện ẩn nút. Một tài khoản có thể có nhiều vai trò theo `user_roles`; cách hợp nhất quyền và giới hạn phạm vi dữ liệu cần chốt.

## Dữ liệu cần dùng

Nền tảng nghiệp vụ: `users`, `roles`, `permissions`, `user_roles`, `role_permissions`, `departments`, `department_users`, `equipment_categories`, `devices`, `units`, `providers`, `equipments`, `equipment_users`, `repair_requests`, `repairs` (15 bảng).

Hai bảng `user_devices`, `auth_refresh_tokens` bổ sung phần phiên trong mô hình nguồn. Toàn bộ 30 bảng đều thuộc phạm vi thiết kế đích; số 15/17 chỉ diễn tả tập con hỗ trợ demo đầu tiên, không phải số bảng của sản phẩm cuối. `provider_categories` và `projects` phải được thể hiện trong thiết kế đầy đủ; xem phụ thuộc ở [rà soát dữ liệu](05-ra-soat-du-lieu.md). JWT/refresh token là phương án theo nguồn, chi tiết cơ chế và hiệu lực phiên vẫn cần Q-09.

## Kịch bản nghiệm thu đề xuất

1. Dùng dữ liệu demo có hai khoa, các vai trò và thiết bị đủ để kiểm tra quyền theo khoa.
2. Cán bộ quản lý thêm thiết bị hợp lệ; nhập lại cùng mã bị từ chối; tải lại trang vẫn xem được thiết bị.
3. Nhân viên khoa tìm thiết bị của khoa mình và tạo yêu cầu báo hỏng; không thao tác được thiết bị khoa khác.
4. Kỹ thuật viên tiếp nhận yêu cầu và ghi phiếu sửa chữa.
5. Đóng yêu cầu sau khi có kết quả; trạng thái thiết bị được cập nhật đúng kết quả đã thống nhất.
6. Xem lại yêu cầu và phiếu sửa chữa, đối chiếu chi phí/thời gian với dữ liệu đã nhập.
7. Đăng xuất/khóa tài khoản và kiểm tra quyền truy cập theo hợp đồng xác thực đã chốt.

Các quy tắc chuyển trạng thái và quan hệ một yêu cầu–nhiều lần sửa chữa là đề xuất phải xác nhận Q-07. Không tự hiểu đóng yêu cầu luôn có nghĩa thiết bị hoạt động tốt.

## Điều chỉnh lịch thay vì tự cắt phạm vi

Nếu thời gian thiếu: ưu tiên hoàn thiện báo cáo thiết kế đủ phạm vi; triển khai và demo lần lượt từng luồng, ghi chính xác phần chưa làm. Không tự loại phân hệ bảo trì/tài sản/kho khỏi phạm vi cuối cùng và không bỏ kiểm thử quyền/toàn vẹn để tăng số màn hình.

Người dùng đã chọn đủ phạm vi ngày 18/10. Các đợt bổ sung vẫn cần lịch phù hợp với hạn cuối sản phẩm chưa biết. Demo nhỏ chạy thật không đồng nghĩa hệ thống đã hoàn thành; bản mockup hoặc dữ liệu giả phải được ghi nhãn rõ trong báo cáo.
