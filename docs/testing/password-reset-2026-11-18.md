# Kiểm thử đặt lại mật khẩu quản trị

Ngày 18/11/2026, `scripts/test-backend.ps1 -BundleWeb` đạt 35 ca trên PostgreSQL tạm 14.22, không lỗi, thất bại hoặc bỏ qua. Lượt cuối dùng Maven offline và hoàn tất trong 59.854 giây. Log local nằm ở `.runtime/password-reset-backend-tests.log`.

Hai ca bổ sung kiểm tra endpoint `PUT /api/v1/administration/accounts/{id}/password`.

- Chỉ tài khoản có vai trò ADMIN và quyền USER_MANAGE được đặt lại mật khẩu. Vai trò tùy chỉnh chỉ có USER_MANAGE bị từ chối.
- Mật khẩu quá ngắn, quá 72 byte UTF-8 hoặc thiếu trường bị từ chối. Các lỗi này giữ phiên hiện tại hoạt động.
- Tài khoản không tồn tại trả 404.
- Sau khi đặt lại, mật khẩu cũ, access token và refresh token cũ bị từ chối. Mật khẩu mới đăng nhập thành công.
- Quyền và trạng thái khóa của tài khoản đích được giữ nguyên. Sự kiện PASSWORD_RESET lưu actor và tài khoản đích, không chứa mật khẩu.

Đăng nhập và đặt lại mật khẩu khóa bản ghi người dùng theo cùng thứ tự. Khóa không thay đổi khóa chính để phối hợp với refresh token và khóa ngoại. Đặt lại mật khẩu khóa phiên trước khi thu hồi token.

Tài khoản và dữ liệu kiểm thử nằm trên PostgreSQL tạm. Kết quả tự động trên đây độc lập với việc áp dụng mật khẩu theo yêu cầu người dùng trên bản demo online.
