# Thông tin và quyết định cần xác nhận

**Quyết định 17/12/2026.** Người dùng xác nhận bỏ cả đề xuất mua sắm và quy trình thanh lý, yêu cầu xóa mềm, xem lại và đọc/xuất Excel. [Bản V12](17-quan-ly-may-va-excel.md) thay thế mô tả thẩm định và quyết định mua sắm, thanh lý trước đó. Giới hạn 500 máy mỗi tệp nhập, chế độ thêm mới và quyền theo EQUIPMENT_WRITE là lựa chọn triển khai của nhóm cần rà soát khi đổi phạm vi. Người dùng tiếp tục yêu cầu gỡ toàn bộ mục Nghiệp vụ tài sản, bao gồm điều chuyển và kiểm kê. Gộp tìm và chọn thiết bị, nhân sự trong một ô. Phiếu cấp vật tư mới chỉ nhận theo khoa. Các phiếu cũ vẫn giữ trong cơ sở dữ liệu.

Ngày 02/12/2026, bản triển khai dùng quản lý thiết bị hoặc quản trị viên nghiệm thu độc lập và nhân viên của khoa xác nhận nhận lại máy. Khi bảo trì hoặc kiểm định không đạt, việc khắc phục được lưu đến khi ghi nhận kết quả kiểm tra lại. Q-05, Q-07 và Q-16 vẫn cần đại diện cơ sở xác nhận vai trò, tiêu chí nghiệm thu và thẩm quyền đưa từng nhóm máy trở lại vận hành. [Quy trình đang dùng](14-quy-trinh-ban-giao-va-khac-phuc.md)

**Quyết định tiếp theo 01/11/2026 — DEC-19:** người dùng đã yêu cầu làm API Gateway theo SRC-01. Đã triển khai Gateway riêng, routing thật và fixture mock; xem [IMPL-23–28](13-api-gateway.md). Quyết định hoãn phần Gateway được thay thế. Q-04 vẫn mở cho tiêu chí nghiệm thu/những thành phần khác, không tự coi đã được miễn. Chưa tạo dịch vụ/deploy Gateway online trong lượt này.

**Cập nhật 01/11/2026:** người dùng yêu cầu tiếp tục hoàn thiện mã. Các luồng bổ sung dùng [IMPL-13–22](12-hoan-thien-nghiep-vu.md); đây là mặc định thực thi để nhóm review, không phải câu trả lời cho Q-05/Q-09/Q-10/Q-11/Q-12/Q-16. Link online cũ đã được người dùng xác nhận chạy trong hội thoại, vì vậy phần Q-15 ghi chưa deploy bên dưới là lịch sử ngày 19/10; bản 0.2 mới chưa push/deploy. Không hỏi lại có làm đủ phạm vi hoặc có làm frontend.

| Mã quyết định bổ sung | Nội dung | Trạng thái |
|---|---|---|
| DEC-16 | Tiếp tục code các phần còn lại, giữ 7 phân hệ và hoãn Gateway | Người dùng yêu cầu 01/11/2026 |
| DEC-17 | Bổ sung giao diện/API, chi tiết kiểm kê, ledger kho và audit bằng migration mới | Lựa chọn thực thi; IMPL-13–22 cần review; không chốt thay giảng viên/bệnh viện |
| DEC-18 | Kiểm tra bản mới local và thêm cấu hình CI; cập nhật online là bước riêng sau review/sao lưu | Chưa push, chưa chạy GitHub Actions hoặc deploy bản mới |

Cập nhật ngày 18/10/2026: đã nhận thông tin trực tiếp từ người dùng về nhóm, mốc báo cáo, phạm vi và việc hoãn Gateway. Các quy tắc nghiệp vụ còn thiếu vẫn được giữ mở. Xác nhận của người dùng không tự được ghi thành xác nhận của giảng viên.

## Thông tin đã nhận ngày 18/10

- Nhóm có 3 người: một người báo cáo, người dùng backend, một người frontend. Cả nhóm chưa biết code, dự định dùng AI hỗ trợ và theo dõi/chỉnh sửa kết quả.
- Bản mềm là Word, nộp tối mai tính theo ngày trao đổi 18/10, tức tối 19/10/2026; chưa có giờ cụ thể hoặc mẫu.
- Báo cáo quá trình vào tuần sau theo lời người dùng, chưa có ngày; người dùng cho rằng demo chạy được sẽ là điểm cộng, chưa xác nhận là yêu cầu bắt buộc.
- Người dùng chọn làm đủ theo hai file nguồn: kế hoạch phải bao quát 7 phân hệ và 30 bảng. Demo nhỏ là đợt đầu, không phải giới hạn sản phẩm cuối.
- API Gateway “tính sau”: hoãn quyết định/triển khai, chưa có bằng chứng được giảng viên miễn yêu cầu.
- Trong lượt tiếp theo cùng ngày 18/10, người dùng yêu cầu bắt đầu code backend. Backend đã được triển khai đợt đầu theo các mặc định [IMPL](09-backend-dot-1.md); không coi các mặc định này là câu trả lời nghiệp vụ từ giảng viên/bệnh viện.
- Sau khi người dùng báo đã thử đúng luồng Swagger, người dùng yêu cầu làm frontend demo và hỏi khả năng mở rộng. Agent chọn React/TypeScript/Vite để triển khai theo [FE-01–FE-07](10-frontend-demo.md); không tự ghi đây là công nghệ do người dùng/giảng viên chỉ định hoặc toàn bộ phần mềm đã nghiệm thu.

## Danh sách câu hỏi

**Bổ sung 19/10:** người dùng đã push GitHub thành công, tạo Neon Free tại Singapore và lưu cấu hình Java; chưa tạo DB Render. Sau khi bàn hướng giữ web và mở rộng tiếp, người dùng yêu cầu tiếp tục các bước online. Lựa chọn triển khai là Render Web Service cho JAR chứa frontend và Neon PostgreSQL; chưa coi kết nối/deploy đã thành công. Thông tin secret do người dùng tự nhập trên Render.

| Mã | Cần biết gì | Bên cần trả lời | Ảnh hưởng / thời điểm cần có |
|---|---|---|---|
| Q-01 | Đã biết nhóm 3 người, phân công báo cáo/BE/FE và chưa biết code. Còn thiếu tên/MSV và số giờ mỗi người | Nhóm | Phân công theo vai trò đã có; chưa giả tên/đóng góp hoặc năng lực review mã |
| Q-02 | Đã biết nộp Word tối 19/10, báo cáo quá trình tuần sau. Còn thiếu giờ nộp, mẫu, ngày báo cáo, hạn sản phẩm cuối và demo có bắt buộc không | Nhóm + giảng viên | Ưu tiên báo cáo; chưa cam kết đủ ứng dụng trước ngày nộp Word |
| Q-03 | Đã chốt với người dùng: làm đủ theo nguồn, bao quát 7 phân hệ/30 bảng; còn cần đối chiếu checklist giảng viên hiện hành | Người dùng đã trả lời; giảng viên khi đối chiếu | Không hỏi lại có làm đủ không; không tự cắt phạm vi xuống MVP |
| Q-04 | Người dùng hoãn Gateway; còn thiếu cách đáp ứng/miễn yêu cầu và ý nghĩa các thành phần khác trong nguồn | Giảng viên; quyết định hoãn từ người dùng | Ghi phần chưa đáp ứng, không giả định API thường thay Gateway riêng |
| Q-05 | Vai trò, quyền đọc/sửa, phạm vi liên khoa, nhiều vai trò, ai được tiếp nhận/duyệt phiếu? | Đại diện nghiệp vụ + nhóm | Mọi API/UI và test quyền; cần trước auth/nghiệp vụ |
| Q-06 | Người dùng đã yêu cầu làm frontend demo; agent chọn React/TypeScript/Vite theo FE-01. Còn ràng buộc giảng viên, triển khai thật và cách phân công bảo trì | Nhóm; giảng viên nếu có ràng buộc | Không hỏi lại có làm frontend demo không; lựa chọn thực thi không tự đồng nghĩa đã được giảng viên duyệt |
| Q-07 | Báo hỏng có tự đổi trạng thái thiết bị không? Bao nhiêu sự cố mở? Một yêu cầu có nhiều lần sửa? Ai xử lý? Đóng/mở lại/không sửa được thế nào? | Đại diện nghiệp vụ + nhóm | Schema sửa chữa, transition và giao dịch; cần trước US-09–US-11 |
| Q-08 | Dữ liệu demo/dự kiến, tải đồng thời, máy chạy, p95/thời gian thao tác và coverage yêu cầu? | Nhóm + giảng viên | Chốt NFR và cách đo; chưa có số định lượng trong nguồn |
| Q-09 | JWT/refresh hay session? Hết hạn, rotation, logout từng/all phiên, khóa tài khoản ảnh hưởng phiên cũ ra sao? Có SSO/email? | Nhóm/architect + nghiệp vụ | Hợp đồng xác thực, bảng phiên, cookie/CSRF/CORS và test |
| Q-10 | Thiết kế đích bao quát đủ 30 bảng; phiên bản 2.0 đã duyệt chưa, có thể bổ sung schema không và PostgreSQL bản nào? | Nhóm + giảng viên | Không hỏi lại có giữ phạm vi 30 bảng không; vẫn cần xử lý mapping và chỗ thiếu dữ liệu |
| Q-11 | Một người thuộc nhiều khoa cùng lúc? Có quay lại khoa nhiều đợt? Phụ trách thiết bị có phải cùng khoa và chỉ một người chính không? | Đại diện nghiệp vụ + nhóm | department_users/equipment_users và quyền theo thời gian |
| Q-12 | Tiền tệ, cách nhập/làm tròn, giá trị hiện tại thủ công hay khấu hao? Serial có duy nhất? Có được đổi mã thiết bị? | Đại diện nghiệp vụ + nhóm | Ràng buộc trường và phạm vi tính năng tài chính |
| Q-13 | Ai đại diện Customer/End-user? Đơn vị/case khảo sát nào? Có biên bản As-Is hoặc yêu cầu từ người thật không? | Nhóm + giảng viên | Charter/As-Is/Gap Analysis; không bịa quy trình hoặc số tổn thất |
| Q-14 | Đã biết báo cáo Word. Còn mẫu trình bày, mục lục, mẫu RTM, định dạng nguồn/ảnh sơ đồ và vị trí OpenAPI | Nhóm + giảng viên | Đóng gói Word đúng mẫu; không coi Markdown đã là bản nộp |
| Q-15 | Đã yêu cầu có link online; hướng Render + Neon đã được tiến hành. Còn kết quả kết nối/deploy, kế hoạch sao lưu và yêu cầu vận hành/HTTPS ngoài demo | Nhóm + giảng viên/đơn vị | Không hỏi lại có đưa online không; chưa nhận định bản cloud đã hoạt động hoặc phù hợp dữ liệu thật |
| Q-16 | Với phạm vi đầy đủ: ai duyệt mua sắm/điều chuyển/thanh lý, cách đóng/mở đợt kiểm kê, chu kỳ bảo trì và mô hình nhập–xuất–tồn/chống giao dịch trùng? | Đại diện nghiệp vụ + nhóm | Hoàn thiện FR-12–FR-28 và các thiếu sót D-09–D-11; phạm vi đã chọn nhưng quy tắc chưa có trong nguồn |

## Sổ quyết định hiện tại

| Mã | Nội dung | Trạng thái | Căn cứ |
|---|---|---|---|
| DEC-01 | Lượt chuẩn bị chỉ tạo tài liệu/kế hoạch và AGENTS.md; chưa cài phần mềm hoặc viết mã ứng dụng | Đã xác định phạm vi công việc hiện tại | Yêu cầu trực tiếp của người dùng ngày 12/10/2026 |
| DEC-02 | Giữ nguyên hai file nguồn và các ảnh sơ đồ có sẵn | Quy ước bảo toàn nguồn | Các nguồn dùng để đối chiếu; không cần chỉnh cho công việc này |
| DEC-03 | Spring Boot + PostgreSQL là hướng kiến trúc đang được đánh giá | Đề xuất, chưa phê duyệt phiên bản/triển khai | Yêu cầu chuẩn bị + nền tảng trong SRC-02 |
| DEC-04 | React cho giao diện | Đã chọn ở mức triển khai demo theo DEC-14, thay trạng thái đánh giá cũ; chưa phải xác nhận từ giảng viên | Q-06, FE-01 |
| DEC-05 | MVP hẹp hồ sơ thiết bị và báo hỏng–sửa chữa | Đã thay thế ngày 18/10: đây chỉ là đợt demo đầu, phạm vi cuối đủ 7 phân hệ | Q-03 và DEC-10 |
| DEC-06 | Roadmap 9 tuần tương đối ban đầu | Không dùng làm lịch gần hạn; được thay bằng kế hoạch Word 19/10 và báo cáo quá trình | Q-02 và DEC-09 |
| DEC-07 | OpenAPI nguồn duy nhất tại docs/api/openapi.yaml | Đề xuất, chưa tạo file | Mâu thuẫn đường dẫn SRC-01; Q-14 |
| DEC-08 | Nhóm 3 người: báo cáo / người dùng backend / thành viên frontend; cả nhóm chưa biết code | Người dùng xác nhận ngày 18/10; tên/MSV chưa có | Trả lời trực tiếp của người dùng |
| DEC-09 | Nộp bản mềm Word tối 19/10; báo cáo quá trình tuần sau, demo là mục tiêu điểm cộng theo người dùng | Người dùng xác nhận ngày 18/10; giờ/ngày báo cáo cụ thể và quy định demo chưa có | Trả lời trực tiếp, tính ngày theo Asia/Bangkok |
| DEC-10 | Làm đủ theo hai file: 7 phân hệ, mô hình 30 bảng; demo triển khai từng đợt | Người dùng chọn ngày 18/10; không tự nhận giảng viên đã duyệt mọi quy tắc | Trả lời trực tiếp của người dùng |
| DEC-11 | API Gateway tính sau | Người dùng quyết định hoãn ngày 18/10; vẫn còn yêu cầu nguồn chưa đáp ứng | Trả lời trực tiếp và COURSE-10 |
| DEC-12 | Bắt đầu triển khai backend | Người dùng yêu cầu trực tiếp ngày 18/10; thay phạm vi chỉ tài liệu trước đây | “hãy bắt đầu code back-end” |
| DEC-13 | Các mặc định IMPL-01–IMPL-12 cho bản chạy thử | Lựa chọn triển khai được ghi rõ; nghiệp vụ thực tế chưa được xác nhận | docs/09-backend-dot-1.md, test report và mã nguồn |
| DEC-14 | Triển khai frontend demo trên backend hiện có; agent chọn React/TypeScript/Vite, giữ khả năng thêm phân hệ | Người dùng yêu cầu làm giao diện; FE-01–FE-07 là lựa chọn triển khai, không suy ra đã duyệt nghiệp vụ hoặc xong đủ 7 phân hệ | Lời người dùng sau khi thử Swagger; docs/10-frontend-demo.md |
| DEC-15 | Chuẩn bị demo online trên Render, PostgreSQL Neon; đóng gói frontend cùng backend thành một JAR | Người dùng yêu cầu tiếp tục ngày 19/10; đang kiểm tra local, chưa xác nhận deploy. Không tự thêm Gateway hoặc CI | Log GitHub, ảnh Neon và docs/11-trien-khai-render-neon.md |

## Mẫu ghi câu trả lời

Khi có câu trả lời, thêm: mã Q; nội dung trả lời nguyên ý; người/nguồn xác nhận; ngày; quyết định được cập nhật; tài liệu/Story/thiết kế bị ảnh hưởng. Nếu câu trả lời chỉ là lựa chọn nội bộ, ghi rõ chưa có giảng viên hoặc đại diện nghiệp vụ xác nhận.

Không điền ngày bắt đầu, tên người, MSV, chữ ký, tỉ lệ đóng góp, kết quả khảo sát hoặc test bằng dữ liệu suy đoán. Mâu thuẫn mới phải được ghi lại và xử lý trước công việc phụ thuộc; các phần độc lập vẫn có thể tiếp tục.

Nhóm duyệt đợt 1 cho bản local. [Quy tắc tạm ngừng máy và xử lý phiếu chờ](14-quy-trinh-ban-giao-va-khac-phuc.md) áp dụng theo quyền đang có. Q-05, Q-07 và Q-16 còn mở cho việc xác nhận thẩm quyền và quy trình tại cơ sở.

## Quyết định đợt 2 cho bản local

Dùng phê duyệt độc lập kể cả ADMIN. Người nghiệm thu xác định yêu cầu kiểm định theo hồ sơ. Đối chiếu thu hồi và kết luận chênh lệch được ghi một lần. Q-05 và Q-16 vẫn cần xác nhận về thẩm quyền, trình tự và cách đính chính tại cơ sở. Theo yêu cầu của nhóm, bỏ biểu đồ so sánh giờ thực tế với kế hoạch trên Tổng quan, giữ nhật ký theo máy.

Nhóm chọn [mô hình 5 vai trò](15-phan-quyen-va-phe-duyet.md) cho bản local. V11 thay thế ngoại lệ Admin cũ. Phê duyệt hai bước áp dụng cho mua sắm và thanh lý, điều chuyển do quản lý khác người lập duyệt.
