# Kế hoạch kiểm thử và quản lý rủi ro

**Bổ sung frontend demo:** đã có build, 5 client tests và 2 kịch bản E2E với Edge/backend thật; xem [bằng chứng frontend](testing/frontend-dot-1.md). Đây là kiểm chứng đợt đầu, không thay các mục tiêu NFR/TC còn TBD hoặc kết luận cả hệ thống đã đạt. React đã được agent chọn để triển khai theo yêu cầu frontend, rủi ro R-03 về kỹ năng nhóm vẫn cần theo dõi bằng hướng dẫn chạy và review thao tác/mã.

Trạng thái: kế hoạch tổng thể; đợt backend 18/10 đã có ứng dụng và 17 integration tests đạt trên PostgreSQL thật, xem [báo cáo kết quả](testing/backend-dot-1.md). Các ca NFR hoặc Scenario chưa thực hiện vẫn là dự kiến. Nguồn yêu cầu kiểm thử/RTM/rủi ro/AI là SRC-01; phạm vi test theo SRS/backlog.

Cập nhật 18/10: kiểm thử đích bao quát đủ 7 phân hệ; TC-01–TC-24 cho đợt đầu và TC-25–TC-58 cho các đợt còn lại. Nhóm chưa biết code, nên việc theo dõi AI phải đi cùng thao tác thử lặp lại và kiểm tra dữ liệu lưu thật. Xem hướng dẫn thực hành trong [kế hoạch báo cáo/demo](08-ke-hoach-nop-bao-cao-va-demo.md). Mốc Word tối 19/10 không có nghĩa được tạo báo cáo test đạt khi chưa chạy.

## Chiến lược kiểm thử

| Mức | Mục đích | Phạm vi đề xuất | Bằng chứng khi thực hiện |
|---|---|---|---|
| Unit | Kiểm tra quyết định nghiệp vụ | Validation, quyền/phạm vi, chuyển trạng thái, giá trị tiền/ngày | File test và kết quả chạy thực tế |
| Integration | Kiểm tra API, DB và giao dịch cùng hoạt động | FK/unique/check, rollback, auth, truy vấn theo khoa, cập nhật cạnh tranh | Test trên PostgreSQL tương ứng bản triển khai; môi trường/seed |
| Functional/UI | Người dùng thực hiện đúng Story | TC-01–TC-24, trạng thái tải/rỗng/lỗi, thao tác bàn phím | Checklist hoặc test tự động, ảnh/bằng chứng phù hợp |
| End-to-end | Một luồng MVP xuyên suốt | Tài khoản → nhập thiết bị → báo hỏng → sửa chữa → xem lịch sử | Demo có thể lặp lại và test report |
| NFR | Chất lượng theo tiêu chí đã duyệt | TC-NFR-01–TC-NFR-06 | Môi trường, dữ liệu, phương pháp và kết quả đo |
| Migration/CI | Khả năng tạo/cập nhật schema và kiểm tra tự động | DB sạch, ràng buộc, API spec/tài liệu, build/test ứng dụng | Lần chạy CI/migration; không dùng lời mô tả thay bằng chứng |

Không chỉ thử trên H2 rồi kết luận tương thích PostgreSQL. Không thử quyền bằng việc nút bị ẩn; gọi trực tiếp API với tài khoản trái quyền và ID khoa khác.

## Ca thử chất lượng dự kiến

| Mã | NFR | Cách kiểm tra | Điều kiện đạt |
|---|---|---|---|
| TC-NFR-01 | NFR-01 | Duyệt route bảo vệ, thử thiếu phiên/trái vai trò/trái khoa/list/detail/history | Không có dữ liệu hay thao tác vượt quyền theo ma trận đã chốt |
| TC-NFR-02 | NFR-02 | Xem DB/response/log và vòng đời phiên | Không có mật khẩu rõ hoặc password hash trong response; token chỉ truyền theo hợp đồng auth, không ghi log; lưu hash theo thiết kế |
| TC-NFR-03 | NFR-03 | Gây lỗi giữa thao tác, thử FK, trùng mã, tiếp nhận/hoàn tất đồng thời | Rollback nhất quán và không có liên kết sai/trùng ngoài quy tắc |
| TC-NFR-04 | NFR-04 | Chạy tải danh sách với cấu hình/dữ liệu cố định | p95/tỉ lệ lỗi/tải đạt ngưỡng đã chốt; hiện TBD |
| TC-NFR-05 | NFR-05 | Người ngoài nhóm thực hiện các nhiệm vụ demo, dùng bàn phím và thử lỗi/rỗng | Tỉ lệ/thời gian hoàn thành theo mục tiêu đã chốt; hiện TBD |
| TC-NFR-06 | NFR-06 | Một người khác làm theo hướng dẫn từ môi trường sạch | Tạo DB, chạy ứng dụng và demo bằng bước ghi trong hướng dẫn; ghi mọi bước thiếu |

Mỗi ca sẽ cần tiền điều kiện, dữ liệu, bước, expected result và actual result khi triển khai. Các Scenario Gherkin ở backlog là đầu vào, chưa thay cho bộ test hoàn chỉnh.

## Dữ liệu thử đề xuất

Dùng hai khoa và tài khoản đại diện các vai trò; thiết bị ở cả hai khoa; một trường hợp chưa có lịch sử và một trường hợp có nhiều yêu cầu/phiếu; dữ liệu cố tình trùng mã, tiền âm, ngày đảo, FK không tồn tại; phiên hết hạn/thu hồi nếu chọn JWT. Số bản ghi hiệu năng chỉ đặt sau Q-08. Không lấy dữ liệu minh họa trong Word làm danh sách người thật để seed.

## Cổng kiểm tra trước bàn giao

- Yêu cầu/đặc tả có người review và không còn câu hỏi ảnh hưởng luồng demo chưa giải quyết.
- Từng Story đã nhận có test chính/phụ/ngoại lệ và quyền; kiểm tra RTM khớp nguồn/spec/mã/test.
- Schema từ DB sạch, OpenAPI và ứng dụng đã được kiểm tra trong môi trường ghi nhận.
- Không có lỗi nghiêm trọng chặn demo hoặc vi phạm quyền; lỗi khác có quyết định xử lý.
- Báo cáo test ghi rõ tổng số ca, số đã chạy/đạt/lỗi/chưa chạy, môi trường và thời điểm. Chưa chạy không được ghi đạt.
- Coverage mã nguồn báo từ công cụ thực tế và nêu loại line/branch; không đồng nhất với độ phủ yêu cầu hoặc chứng minh không còn lỗi.

## Sổ rủi ro đề xuất

Mức trong bảng là đánh giá định tính ban đầu, chưa phải số liệu đo.

| Mã | Rủi ro | Mức | Dấu hiệu | Biện pháp | Trách nhiệm đề xuất |
|---|---|---|---|---|---|
| R-01 | Phạm vi đầy đủ lớn hơn thời gian gần hạn | Cao | Cố hoàn thành tất cả code trước nộp Word | Giữ đủ phạm vi, chia đợt; báo cáo thiết kế và trạng thái thật; deadline sản phẩm cuối cần biết | Người báo cáo + BE + FE |
| R-02 | DDL theo MySQL không chạy PostgreSQL | Cao | AUTO_INCREMENT/DATETIME còn trong schema | Rà soát D-02, chạy migration DB sạch và test PostgreSQL | BE/Data |
| R-03 | React vượt kỹ năng nhóm | Trung bình/cao tùy Q-01 | Tốn Sprint cho form/routing/auth | Chốt Q-06 theo năng lực; wireframe nhỏ và mock API; cân nhắc Thymeleaf | FE/QA + PO |
| R-04 | Yêu cầu Gateway/CI tuần 3 chưa được hiểu đúng | Cao | C2 và sản phẩm nộp khác checklist | Chốt Q-04/Q-14 sớm, dành thời gian riêng cho T01-10/T01-12 | Architect |
| R-05 | Dữ liệu sửa chữa/trạng thái lệch nhau | Cao | Đóng request nhưng phiếu hoặc thiết bị chưa đổi | Chốt Q-07, giao dịch/kiểm tra xung đột và test rollback | BE |
| R-06 | Truy cập dữ liệu khoa khác | Cao | Thay ID/param vẫn đọc được | Quyền/backend filter trên mọi route và test liên khoa | BE + QA |
| R-07 | Báo cáo/SRS không khớp ứng dụng | Cao | Ghi chức năng sau MVP là đã làm | Cập nhật RTM theo từng Story, chỉ ghi trạng thái có bằng chứng | BA + QA |
| R-08 | Cả nhóm chưa biết code, deadline Word 19/10, demo chưa có ngày cụ thể | Cao | Dùng lịch 9 tuần cũ hoặc lời AI khẳng định để cam kết | Ưu tiên kế hoạch B19, làm demo từng luồng, chạy và kiểm tra dữ liệu thay vì chỉ nhìn mã | Cả nhóm |

## Nợ kỹ thuật và kiểm chứng AI

Sổ nợ kỹ thuật tương lai có mã, mô tả, lý do, ảnh hưởng, người phụ trách, thời điểm xử lý và test liên quan. Không dùng nhãn nợ kỹ thuật để hoãn lỗi quyền hoặc toàn vẹn dữ liệu quan trọng. Chỉ ghi "đã xử lý" sau khi kiểm tra.

AI/Codex có thể hỗ trợ tổng hợp nguồn, viết tài liệu, đề xuất thiết kế, và sau khi được yêu cầu triển khai thì hỗ trợ mã/test. Người nhóm phải review độc lập và thử lại kết quả. Với mỗi sản phẩm đáng kể, ghi công cụ, phạm vi dùng, file/phiên bản, người kiểm chứng, cách kiểm tra và lỗi phát hiện; không tạo bằng chứng khảo sát/test/commit history giả.

Mẫu ghi nhận: `AI-xx | ngày | công cụ | công việc | file/phiên bản | người review | kiểm tra thực tế | kết quả`. Lượt chuẩn bị hiện tại do Codex tạo dự thảo; người kiểm chứng của nhóm chưa được xác định. Không xem tự rà soát tài liệu của AI là nghiệm thu độc lập.
