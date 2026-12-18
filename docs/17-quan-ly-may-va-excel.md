# Hướng dẫn quản lý hồ sơ máy và Excel

## 1. Xóa mềm và xem lại

Đăng nhập bằng vai trò quản lý thiết bị. Trong **Thiết bị y tế → Đang theo dõi**, tìm máy bằng mã hoặc tên. Chọn **Xóa**, nhập lý do ngừng sử dụng rồi chọn **Xác nhận xóa**. Hồ sơ được giữ nguyên mã, khoa, giá trị và lịch sử. Phân công vận hành hiện tại kết thúc.

Máy bị ẩn khỏi danh sách vận hành, biểu đồ hiện trạng và lịch đến hạn. Chi phí sửa chữa và nhật ký đã ghi vẫn thuộc kỳ phát sinh. Các đợt kiểm kê cũ giữ nguyên dữ liệu đã chụp.

- Mở **Đã xóa → Chi tiết** để xem lý do, thời gian và lịch sử.
- Chọn **Khôi phục → Xác nhận khôi phục** để đưa máy về trạng thái trước khi xóa. Rà soát và phân công lại người vận hành nếu cần.
- Khi có phiếu sửa chưa xong, máy chờ bàn giao ban đầu hoặc việc khắc phục còn mở, hãy hoàn tất nghiệp vụ trước. Nếu người khác vừa thay đổi hồ sơ, tải lại danh sách trước khi xác nhận.

## 2. Nhập một tệp Excel

1. Mở **Thiết bị y tế → Đang theo dõi → Nhập Excel → Tải tệp mẫu**.
2. Ở trang **Thiết bị**, mỗi hàng là một máy. Điền mã thiết bị, tên thiết bị, khoa/phòng và loại thiết bị. Các cột có dấu * là bắt buộc. Đối chiếu tên hoặc mã ở trang **Danh mục**. Khi tên trùng, dùng mã hoặc chọn mục trong danh sách.
3. Giữ mã máy và serial ở định dạng văn bản để bảo toàn số 0 đầu. Phân loại rủi ro nhận A, B, C hoặc D. Các cột giá nhận số không âm, tối đa 13 chữ số phần nguyên và 2 chữ số thập phân. Dán giá trị thay cho công thức.
4. Chọn tệp .xlsx dung lượng tối đa 5 MB, tối đa 500 máy mỗi lần. Xem trước các dòng. Sửa lỗi theo dòng và chọn lại tệp nếu cần.
5. Chọn **Xác nhận nhập**. Mọi máy mới đều chờ nghiệm thu. Mã đã tồn tại, kể cả mã máy đã xóa, bị từ chối. Nếu một dòng lỗi thì cả lô chưa được ghi. Không dùng nhập Excel để cập nhật hồ sơ đã có.

## 3. Xuất Excel

Chọn danh sách, lọc khoa, trạng thái và bấm **Tìm** nếu có từ khóa. Chọn **Xuất Excel**. Tệp chứa tất cả các trang khớp bộ lọc trong phạm vi tài khoản. Mục Đã xóa có thêm ngày và lý do xóa. Trạng thái cùng các trường xóa chỉ để đối chiếu khi xuất.

## 4. Chọn thiết bị, nhân sự và cấp vật tư

Tại **Bảo hành / bảo trì**, bấm vào ô **Lọc theo thiết bị** và nhập tên hoặc mã máy. Bấm vào kết quả hoặc dùng phím ↑, ↓ rồi Enter. Bấm dấu × để bỏ lọc. Khi chọn nhân sự, tìm bằng họ tên hoặc tên đăng nhập.

Tại **Kho vật tư → Cấp phát vật tư**, chọn vật tư, nhập số lượng, chọn **Khoa nhận**, ghi chứng từ hoặc lý do và xác nhận. Phiếu mới chỉ cấp cho khoa. Lô thu hồi hoặc quá hạn không được cấp. Các bút toán cũ được giữ để truy xuất.

## 5. Phạm vi và kiểm thử

Bản local đã gỡ mục Nghiệp vụ tài sản cùng các API điều chuyển, kiểm kê, mua sắm và thanh lý. Nghiệm thu máy mới và nhận lại máy sau sửa chữa vẫn hoạt động. Dữ liệu phiếu trước đây được giữ để bảo toàn lịch sử. Không còn gán quyền quyết định tài sản cho giám đốc. [Quyền hiện hành](15-phan-quyen-va-phe-duyet.md) · [Đặc tả API](api/openapi.yaml).

Kết quả local ngày 17/12/2026 gồm 50/50 ca backend trên PostgreSQL tạm, 5/5 ca client, 15/15 ca giao diện trên Edge với bản build thử và dữ liệu riêng. Ca Excel kiểm tra tải tệp mẫu, báo danh mục sai, nhập máy, xuất theo bộ lọc, giữ số 0 đầu của serial, xóa, xem và khôi phục.
