# Năm vai trò và hai bước phê duyệt

Đây là mô hình được chọn cho bản đồ án local. Thẩm quyền, hạn mức và người ký thực tế vẫn cần bệnh viện xác nhận theo Q-05 và Q-16.

| Vai trò | Tài khoản demo | Công việc |
|---|---|---|
| Quản trị hệ thống | admin | Quản lý tài khoản, vai trò và quyền. Xem 15 sự kiện gần nhất trong nhật ký hoạt động. Không xử lý tài sản, kho hoặc phiếu. |
| Ban giám đốc | director | Xem hiện trạng, chi phí, hồ sơ và lịch sử thiết bị toàn viện. Xem kết quả thẩm định, quyết định mua sắm hoặc thanh lý. |
| Quản lý thiết bị | manager, manager2 | Quản lý khoa, danh mục, thiết bị, phân công, kỹ thuật, kho, kiểm kê. Nghiệm thu, thẩm định, duyệt điều chuyển độc lập. |
| Kỹ thuật viên | technician | Tiếp nhận, ghi kết quả sửa chữa, bảo trì và kiểm định. Đọc kho. |
| Nhân viên khoa | staff | Theo dõi máy tại khoa được giao, báo hỏng, đề nghị mua, nhận máy và ghi nhật ký sử dụng. |

## Mua sắm

1. Nhân viên khoa lập đề xuất tại **Nghiệp vụ tài sản → Mua sắm**. Người quản lý cũng có thể lập đề xuất.
2. Trong **Tổng quan → Nhu cầu mua bổ sung**, quản lý khác người lập đối chiếu thiết bị cùng loại. Chọn **Thẩm định và trình** để chuyển cấp hoặc **Từ chối** để kết thúc. Cả hai lựa chọn đều cần nhận xét.
3. Ban giám đốc xem ý kiến thẩm định, số máy và dự toán trên Tổng quan. Chọn **Duyệt** hoặc **Từ chối** kèm lý do. Việc duyệt mua không tự tạo tài sản hay chứng từ thanh toán.

## Thanh lý và điều chuyển

- Quản lý lập phiếu tại **Nghiệp vụ tài sản → Thanh lý**. Tài khoản quản lý thứ hai xem chi tiết và thẩm định. Ban giám đốc mở **Phiếu thanh lý** để xem nhận xét và quyết định. Thẩm định chưa làm thay đổi giá trị hoặc trạng thái máy.
- Điều chuyển giữ một bước duyệt bởi người quản lý khác người lập. Chỉ đổi khoa khi nhân viên khoa đích xác nhận nhận máy.
- Quản lý lập máy mới cần một quản lý khác nghiệm thu. Sau sửa, người nghiệm thu phải độc lập với người sửa và ghi kết quả.

## Dữ liệu và phân quyền

V11 chuyển phiếu mua sắm và thanh lý còn chờ về CHO_THAM_DINH, giữ mã, người lập, nội dung và tăng phiên bản. Không tạo nhận xét hồi tố cho phiếu cũ. Thẩm định đạt chuyển sang CHO_DUYET. Người lập có thể hủy khi còn chờ và phải ghi lý do. Trạng thái kết thúc là DA_DUYET, TU_CHOI hoặc DA_HUY. Người lập, người thẩm định và người quyết định phải khác nhau.

ADMIN và DIRECTOR sử dụng riêng từng tài khoản. Quyền USER_MANAGE và ASSET_DECIDE được dành riêng cho hai vai trò tương ứng. Nếu dữ liệu cũ có nhiều vai trò, hệ thống giới hạn theo ADMIN trước, rồi DIRECTOR. Người quản trị cần rà soát phân công cũ khi chuyển môi trường. Khi bật demo, cơ sở dữ liệu mới hoặc bản trình diễn local khởi tạo hai tài khoản bổ sung. Bản Render của nhóm khởi tạo tài khoản còn thiếu trong lần bổ sung dữ liệu BV26, dùng cấu hình mật khẩu demo phía máy chủ. Không thay mật khẩu của tài khoản đã tồn tại.
