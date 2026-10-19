# Kế hoạch nộp báo cáo Word và chuẩn bị demo

Cập nhật 18/10/2026 theo thông tin trực tiếp từ người dùng. Tài liệu này thay kế hoạch 9 tuần ban đầu ở mức ưu tiên gần hạn. Đầu ra trong kế hoạch chưa phải kết quả đã đạt.

## Mốc và phạm vi đã biết

- Nhóm có 3 người: một người tổng hợp báo cáo, người dùng backend, một người frontend. Cả nhóm chưa biết code, dự định dùng AI hỗ trợ và theo dõi/chỉnh sửa kết quả. Tên/MSV chưa cung cấp.
- Nộp bản mềm **Word tối 19/10/2026**; chưa có giờ cụ thể, mẫu hoặc giới hạn trang.
- Báo cáo quá trình tuần sau, chưa có ngày; demo chạy được là mục tiêu điểm cộng theo người dùng, chưa xác nhận là yêu cầu bắt buộc của giảng viên.
- Phạm vi cuối đủ theo hai nguồn: 7 phân hệ và mô hình 30 bảng; không tự bỏ chức năng vì mới demo được một luồng.
- API Gateway hoãn quyết định theo người dùng. Yêu cầu COURSE-10 vẫn tồn tại, chưa được coi là hoàn thành hoặc được miễn.

## Ưu tiên hiện hành

**Tiến độ demo mới:** đã có giao diện React gọi backend thật, đủ luồng thiết bị → báo hỏng → tiếp nhận → hoàn tất → lịch sử. Nhóm có thể thao tác theo [hướng dẫn giao diện](../frontend/README.md) và dùng [kết quả kiểm thử frontend](testing/frontend-dot-1.md) để mô tả đúng tiến độ. Người dùng đã báo thử Swagger thành công; đây là thông tin do người dùng cung cấp, khác với bằng chứng tự động. Các màn hình còn lại vẫn cần thiết kế/triển khai; chưa có file Word do lượt này tạo.

Báo cáo Word trình bày đủ phạm vi, thiết kế và tiến độ thật. Demo sau đó chứng minh từng luồng chạy, lưu dữ liệu và xử lý lỗi. Chưa có cơ sở cam kết phần mềm đủ 7 phân hệ hoàn thành trước mốc Word hoặc báo cáo quá trình. Cũng chưa có cơ sở tự miễn các sản phẩm kỹ thuật mà SRC-01 yêu cầu ở mốc môn học.

## Phân công đến mốc Word

| Phụ trách | Công việc | Đầu ra | Cần hiểu để trình bày |
|---|---|---|---|
| Thành viên báo cáo | Thu mẫu, lập một file Word gốc, ghép nội dung, mục lục/chú thích/tham khảo/phân công | Bản Word thống nhất, danh sách nội dung thiếu | Bài toán, 7 phân hệ, tiến độ và giới hạn |
| Người dùng — backend | Soát 30 bảng, quan hệ/khóa, vấn đề D; kiến trúc/API và luồng xử lý | ERD/từ điển dữ liệu dự thảo, mô tả API/lỗi, trạng thái kỹ thuật thật | Dữ liệu lưu đâu, kiểm tra quyền và xử lý sửa chữa thế nào |
| Thành viên frontend | Danh sách màn hình đủ 7 phân hệ, luồng thao tác, wireframe/mockup, kịch bản demo | Ảnh thiết kế ghi nhãn mockup, bảng màn hình ↔ chức năng/API | Người dùng nhập gì, thấy gì và dữ liệu được đọc lại ra sao |

Phân công theo vai trò đã được người dùng cung cấp; tên và tỉ lệ đóng góp chưa có. Cả ba cùng đọc chéo và thao tác thử. Không coi nhóm đã có người đủ năng lực review mã chuyên môn chỉ vì có người BE/FE.

## Việc đến tối 19/10

| Mã | Thời điểm mục tiêu | Việc cần làm | Chủ trì | Kiểm tra đầu ra |
|---|---|---|---|---|
| B19-01 | Ngay phiên làm việc tiếp theo | Thu mẫu Word, giờ nộp, checklist và thông tin nhóm | Báo cáo | Có nguồn hoặc ghi chưa có; không giả tên/MSV/chữ ký |
| B19-02 | Trước ghép báo cáo 19/10 | Rà soát yêu cầu, Story, RTM đủ 7 phân hệ | Cả nhóm | Không còn coi kho/bảo trì/tài sản là ngoài phạm vi cuối |
| B19-03 | Đợt hoàn thiện thiết kế 19/10 | Hoàn thiện Use Case, C4, DFD, ERD, Class, Activity, 2–3 Sequence theo checklist | BE cung cấp nội dung, FE soát luồng, báo cáo ghép | Có nguồn + ảnh, khớp dữ liệu và đọc được trong Word |
| B19-04 | Song song B19-03 | Wireframe và bảng màn hình đủ 7 phân hệ | FE | Phân biệt mockup với ứng dụng đã chạy |
| B19-05 | Sau khi có nội dung | Ghép các phần yêu cầu/quy trình/kiến trúc/dữ liệu/UI/test plan vào Word | Báo cáo | Mục lục/chú thích/tham khảo rõ, đọc chéo được |
| B19-06 | Trước kết luận tiến độ | Đối chiếu DDL/OpenAPI/Gateway/CI theo nguồn | BE + báo cáo | Chưa có ghi chưa có; không đánh dấu đạt từ kế hoạch |
| B19-07 | Trước giờ nộp, chừa thời gian sửa | Soát lỗi Word, hình/bảng, ID, thuật ngữ và trạng thái | Cả nhóm | Mỗi người đọc phần của người khác, sửa trước bản cuối |
| B19-08 | Trước giờ nộp chính thức | Mở lại file cuối, sao lưu và nộp đúng nơi | Báo cáo | File mở được, phiên bản rõ; thành viên tự nộp và giữ xác nhận |

Giờ cụ thể cần người dùng cung cấp. Nếu không hoàn thành sơ đồ/sản phẩm kỹ thuật theo checklist, ghi rõ thiếu sót và hỏi hướng dẫn giảng viên; không báo cáo như đã đáp ứng. Các mã T cũ tiếp tục dùng cho công việc kỹ thuật, B19 dành cho mốc báo cáo này.

## Khung nội dung Word đề xuất

Chỉnh theo mẫu giảng viên nếu có:

1. Thông tin đề tài, nhóm, phân công.
2. Bối cảnh, mục tiêu, stakeholders, As-Is và so sánh giải pháp. Chưa khảo sát phải phân biệt giả thuyết/việc cần làm; không viết phỏng vấn giả.
3. Phạm vi đủ 7 phân hệ; BR/UR/FR/NFR, vai trò và quyền dự thảo.
4. User Stories/Gherkin, Use Case, Activity và DFD.
5. C4, Class, Sequence, lựa chọn công nghệ và trạng thái Gateway.
6. ERD/từ điển 30 bảng, vấn đề PostgreSQL và thay đổi schema cần bổ sung.
7. Thiết kế API/màn hình, hợp đồng FE–BE; phân biệt đặc tả với API đã chạy.
8. Quy trình, kế hoạch theo mốc, backlog, phân công và quản lý rủi ro/AI.
9. Kế hoạch test, RTM, tiến độ có bằng chứng, phần chưa làm và bước tiếp.
10. Tài liệu tham khảo/phụ lục theo yêu cầu.

Markdown hiện có là đầu vào, **chưa phải báo cáo Word hoàn chỉnh**. Còn thiếu bộ sơ đồ nguồn/ảnh đầy đủ, đặc tả mọi UC, DDL/OpenAPI/CI và test report đã chạy. Không đổi đuôi file để coi là đã có .docx hợp lệ.

## Demo cho báo cáo quá trình

Sau khi có ngày báo cáo và người dùng yêu cầu triển khai, thực hiện lần lượt; chưa cam kết mỗi mốc mất một ngày:

| Mốc | Đầu ra chạy thật | Điều kiện chuyển tiếp |
|---|---|---|
| DMO-01 | Kiểm tra/cài công cụ cần thiết, tạo khung FE/BE và DB | Tắt/mở và khởi động lại theo hướng dẫn được |
| DMO-02 | Danh sách thiết bị đọc từ API và PostgreSQL | Tải lại vẫn đọc được, xác định rõ dữ liệu từ DB hay mock |
| DMO-03 | Đăng nhập/quyền, thêm và tìm thiết bị | Thử trùng mã, trường bắt buộc và gọi trái quyền; dữ liệu lưu thật |
| DMO-04 | Báo hỏng → tiếp nhận → ghi sửa chữa → lịch sử | Liên kết đúng, lỗi không lưu một phần; BE và FE đều thao tác lại được |
| DMO-05 | Tập demo và chuẩn bị bằng chứng quá trình | Chạy trên máy trình bày; nói rõ phần còn thiếu và kế hoạch đủ phạm vi |

Nếu chỉ đủ DMO-02, trình bày đúng demo một chức năng. Có DMO-04 là một luồng chạy thật, vẫn phải thực hiện T05 cho các phân hệ còn lại. Không gọi dữ liệu mock là kết nối DB hoặc demo nhỏ là hoàn thành hệ thống.

## Theo dõi AI khi chưa biết code

Mỗi vòng giao một đầu ra nhỏ với dữ liệu vào/kết quả mong đợi. Trước khi nối FE/BE, thống nhất tên trường, URL/method, kiểu dữ liệu và lỗi trong một nguồn API; không để hai phía tự phát minh hai hợp đồng.

Với từng chức năng, nhóm kiểm tra sáu việc:

1. Khởi động bằng các bước nào? Tắt rồi mở lại có được không?
2. Người dùng nhập gì, thấy gì, tài khoản nào được phép?
3. Dữ liệu là mock, chỉ ở trình duyệt, hay đã lưu PostgreSQL?
4. Tải lại trang/khởi động lại có đọc lại dữ liệu không?
5. Nhập sai, trùng mã, gọi trái quyền hoặc mất kết nối thì thế nào?
6. Kiểm tra nào đã chạy thật, kết quả ở đâu và mục nào chưa chạy?

Ghi lỗi bằng các bước lặp lại: tài khoản/màn hình → đầu vào → thao tác → kết quả thực tế → kết quả mong đợi. Không gửi secret/token/password thật. Yêu cầu AI sửa đúng lỗi và kiểm tra lại phần liên quan; tránh sửa cả hệ thống cùng lúc khi chưa rõ nguyên nhân.

Nhờ AI giải thích ngắn controller/service/repository, file đã đổi và luồng dữ liệu để người phụ trách hiểu phần mình. Thao tác thử và kết quả AI tự báo không thay hoàn toàn review mã chuyên môn; không cam kết chất lượng chỉ vì AI nói đã xong.

Khi bắt đầu mã nguồn, dùng Git/lưu phiên bản cho từng phần đã kiểm tra, tạo khả năng quay lại trước sửa lớn. Không tạo commit history giả hoặc ghi test đạt khi chưa chạy.

## Kết quả lần cập nhật này

Ở lượt lập kế hoạch ban đầu chưa tạo ứng dụng. Sau đó cùng ngày 18/10, người dùng đã yêu cầu bắt đầu backend: hiện có API đợt 1, PostgreSQL local, migration 30 bảng, OpenAPI và 17 integration tests đạt. Xem [bản cập nhật backend](09-backend-dot-1.md). Đây là phần backend của các mốc demo, chưa có frontend/E2E trình duyệt. Word và bộ sơ đồ đầy đủ vẫn chưa được tạo; phạm vi cuối 7 phân hệ chưa hoàn thành.
