# Năm vai trò trong quản lý thiết bị

Đây là mô hình được chọn cho bản đồ án local. Thẩm quyền, hạn mức và người ký thực tế vẫn cần bệnh viện xác nhận theo Q-05 và Q-16.

| Vai trò | Tài khoản demo | Công việc |
|---|---|---|
| Quản trị hệ thống | admin | Quản lý tài khoản, vai trò và quyền. Xem 15 sự kiện gần nhất trong nhật ký hoạt động. Không xử lý tài sản, kho hoặc phiếu. |
| Ban giám đốc | director | Xem hiện trạng, chi phí, hồ sơ và lịch sử thiết bị toàn viện. |
| Quản lý thiết bị | manager, manager2 | Quản lý khoa, danh mục, thiết bị, phân công, kỹ thuật và kho. Cấp vật tư cho khoa. Nghiệm thu độc lập. Xóa mềm, khôi phục và nhập Excel. |
| Kỹ thuật viên | technician | Tiếp nhận, ghi kết quả sửa chữa, bảo trì và kiểm định. Đọc kho. |
| Nhân viên khoa | staff | Theo dõi máy tại khoa được giao, báo hỏng, nhận máy và ghi nhật ký sử dụng. |

## Nghiệm thu và giao nhận

- Khi quản lý lập hồ sơ máy mới, một quản lý khác phải nghiệm thu. Sau sửa chữa, người nghiệm thu phải độc lập với người sửa và người ghi kết quả.
- Nhân viên thuộc khoa nhận xác nhận bàn giao máy mới hoặc máy sau sửa chữa.

## Quản lý hồ sơ máy từ V12

Người có quyền đọc được xuất Excel trong phạm vi được giao. Nhập, xóa, xem lại máy đã xóa và khôi phục yêu cầu thêm quyền ghi. [Cách thao tác và điều kiện xử lý](17-quan-ly-may-va-excel.md).

Đã gỡ mục Nghiệp vụ tài sản gồm mua sắm, thanh lý, điều chuyển và kiểm kê. Tài khoản quản trị hệ thống và giám đốc vẫn dùng vai trò riêng. Phiếu cũ được bảo toàn trong cơ sở dữ liệu.
