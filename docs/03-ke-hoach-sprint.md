# Kế hoạch Sprint và công việc

**Thay đổi 17/12/2026.** Phạm vi V12 chuyển mua sắm, thanh lý, điều chuyển và kiểm kê sang lịch sử. Bổ sung US-30–33. Kiểm tra phiếu chỉ cấp theo khoa và ô tìm chọn dùng chung. Kiểm tra migration, thao tác xóa, khôi phục, nhập và xuất trên PostgreSQL, Edge. Trước khi nộp cần thay các kịch bản nghiệp vụ tài sản trong báo cáo và video bằng quản lý hồ sơ máy, đối chiếu lại số liệu. Xem [bản V12](17-quan-ly-may-va-excel.md).

Đợt 02/12/2026 tập trung vào sửa chữa, khắc phục kết quả không đạt và giao nhận điều chuyển. Công việc tiếp theo về mượn máy và quản lý lô cần xác nhận tại cơ sở. [Luồng nghiệp vụ và câu hỏi khảo sát](14-quy-trinh-ban-giao-va-khac-phuc.md)

**Gateway 01/11/2026:** theo yêu cầu tiếp theo đã triển khai phần khung/routing/mock của T01-10; thêm module vào kiểm thử/đóng gói và CI. Xem [Gateway](13-api-gateway.md). Chưa chạy CI trên GitHub, chưa deploy Gateway; T01-10 không tự đóng phần nghiệm thu các thành phần khác của môn học.

**Cập nhật 01/11/2026:** đã triển khai phần mã nghiệp vụ cho US-13–US-29: quản trị/khoa/danh mục, kỹ thuật, tài sản và kho. T04/T05 có mã và bằng chứng kiểm chứng local; chưa đóng các việc review nghiệp vụ, UML/DFD/ERD/bộ hồ sơ và nghiệm thu. T01-10 đã có cấu hình CI nhưng chưa chạy GitHub; Gateway vẫn hoãn. Đợt tiếp theo ưu tiên nhóm review quy tắc, thử bản 0.2, cập nhật báo cáo và triển khai sau sao lưu. Xem [chi tiết](12-hoan-thien-nghiep-vu.md); lịch tương đối cũ bên dưới không trở thành deadline mới.

Trạng thái cập nhật 18/10/2026: nhóm đã xác nhận có 3 người, một người báo cáo, người dùng backend và một người frontend; cả nhóm chưa biết code. Mốc gần nhất là nộp Word tối 19/10/2026; báo cáo quá trình tuần sau chưa có ngày. Xem [kế hoạch ưu tiên hiện hành](08-ke-hoach-nop-bao-cao-va-demo.md).

Sau yêu cầu code backend: T01-07 đã có migration 30 bảng chạy trên DB sạch, T01-09 có OpenAPI tự sinh, T02/T03 có triển khai/test đầu tiên. Chưa đóng toàn bộ các việc này vì còn phần review/spec/tài liệu, và T01-10 Gateway/CI chưa thực hiện. Đối chiếu [bằng chứng backend](09-backend-dot-1.md) cùng [test report](testing/backend-dot-1.md), không tự đánh dấu mọi T hoàn thành từ sự tồn tại của mã.

Roadmap 9 tuần bên dưới là **phương án tham chiếu ban đầu đã bị thay thế cho việc lập lịch gần hạn**, không được gắn lại thành lịch hiện hành. Giữ mã T để truy vết danh sách công việc; tuần/Sprint cũ chỉ cho biết nhóm việc. Phạm vi cuối là đủ theo nguồn, các đợt sau US-12 không còn tùy chọn cắt bỏ. Gateway T01-10 được hoãn quyết định, chưa hoàn thành/chưa được miễn yêu cầu.

## Quy trình đề xuất

**Triển khai online 19/10:** GitHub đã có mã; Neon đã tạo, chưa nối ứng dụng. Đã chuẩn bị Dockerfile/profile cloud và kiểm tra JAR local; cần người dùng push các file mới rồi cấu hình Render/Neon theo [hướng dẫn](11-trien-khai-render-neon.md). T01-10 Gateway/CI vẫn chưa hoàn tất. [Bằng chứng local](testing/deployment-local.md) không thay kiểm thử link online.

**Tiến độ bổ sung:** frontend demo đã có cho đăng nhập, thiết bị và sửa chữa; T02/T03 có thêm bằng chứng UI/E2E ở [frontend](10-frontend-demo.md) và [kiểm thử](testing/frontend-dot-1.md). Phần giao diện quản trị/các phân hệ sau, tài liệu Word và T01-10 vẫn còn; không đánh dấu trọn Sprint hoàn tất.

Dùng Scrum với Sprint 2 tuần sau một tuần chuẩn bị. Lý do: phạm vi đồ án và quy tắc nghiệp vụ còn phải làm rõ; mỗi Sprint tạo phần có thể kiểm tra và điều chỉnh. Dùng board `Todo → In progress → Review → Done`, gắn mã việc và người phụ trách; hạn chế mỗi người một việc triển khai chính đang làm.

Họp lập Sprint trước khi bắt đầu, trao đổi tiến độ ngắn theo lịch nhóm, Review và Retrospective cuối Sprint. Đây là nhịp gợi ý, không phải lịch đã thống nhất.

## Roadmap

| Sprint | Tuần tương đối | Mục tiêu | Điều kiện kết thúc |
|---|---|---|---|
| 0 | 1 | Khảo sát, chốt phạm vi, nhóm, quy trình; chuẩn bị Git/CI | Biết phạm vi, trách nhiệm và lịch; có kế hoạch công cụ/CI, không còn Q trọng yếu chưa xử lý |
| 1 | 2–3 | SRS, mô hình, dữ liệu, OpenAPI và khung Gateway theo SRC-01 | Checklist thiết kế được kiểm tra; spec/DDL/khung chạy hoặc ghi rõ phần chưa đạt |
| 2 | 4–5 | Đăng nhập/quyền, khoa, danh mục và hồ sơ thiết bị | Demo Story US-01–US-08; test liên quan, RTM và tài liệu cập nhật |
| 3 | 6–7 | Báo hỏng, xử lý sửa chữa và xem lịch sử | Demo luồng US-09–US-12; kiểm tra lỗi/quyền/trạng thái/cạnh tranh dữ liệu |
| 4 | 8–9 | Hoàn thiện, kiểm thử tích hợp, đóng gói và báo cáo | Test Report trung thực, tài liệu cài đặt/sử dụng, demo có thể lặp lại |

Không dùng lịch 9 tuần để cam kết thời điểm hoàn thành. Mốc Word 19/10 đã có; hạn sản phẩm cuối, giờ mỗi người và ngày demo vẫn chưa biết. Lập các đợt triển khai tiếp theo mà không tự cắt phân hệ đã chọn. Không đặt Story Point hoặc vận tốc khi chưa có cơ sở.

## Danh sách công việc

Tất cả công việc triển khai bên dưới chưa hoàn thành; bộ tài liệu chỉ hỗ trợ lập kế hoạch. T00-01 đã có đầu vào một phần từ người dùng ngày 18/10, chưa đóng toàn bộ câu hỏi. BA là người tổng hợp báo cáo, BE là người dùng, FE là thành viên frontend. QA do cả ba cùng thực hiện; chưa có bằng chứng ai có năng lực chuyên môn review mã độc lập.

| Mã | Sprint | Công việc | Đầu vào/phụ thuộc | Trách nhiệm đề xuất | Bằng chứng hoàn thành |
|---|---|---|---|---|---|
| T00-01 | 0 | Xác nhận Q-01–Q-06, lịch và checklist hiện hành | Hai nguồn và giảng viên | BA | Sổ quyết định có người trả lời/ngày |
| T00-02 | 0 | Khảo sát As-Is, stakeholders, benchmark/gap | Đơn vị hoặc tình huống được chấp thuận | BA + FE/QA | Biên bản/dữ liệu khảo sát; phân biệt quan sát và giả định |
| T00-03 | 0 | Chốt Charter, To-Be, phạm vi và DoR/DoD | T00-01, T00-02 | BA | Phạm vi và trách nhiệm đã duyệt |
| T00-04 | 0 | Chuẩn bị repository, board, nhánh và CI ban đầu | Cho phép bước triển khai | BE + FE/QA | Repository/board, lần chạy CI có bằng chứng |
| T01-01 | 1 tuần 2 | Hoàn thiện BR/UR/FR/NFR và SRS | T00-03, Q-08 | BA | Review SRS, không còn TBD trọng yếu cho MVP |
| T01-02 | 1 tuần 2 | Rà soát INVEST, bổ sung Gherkin và đặc tả mọi Use Case | T01-01, Q-05, Q-07 | FE/QA + BE | Story đủ nhỏ, luồng chính/phụ/ngoại lệ và quyền |
| T01-03 | 1 tuần 2 | Vẽ Use Case, DFD Context/Level 1, Activity | T01-01, T01-02 | BE + BA | Nguồn/ảnh; kiểm tra luồng và kho dữ liệu |
| T01-04 | 1 tuần 2 | Hoàn thiện RTM và review SRS | T01-01–T01-03 | BA + FE/QA | Mọi yêu cầu nghiệp vụ đã chọn có đường truy vết |
| T01-05 | 1 tuần 3 | Chốt C4 C1/C2 và lựa chọn React | Q-04, Q-06 | BA | ADR, sơ đồ nguồn/ảnh, giao thức/rành giới rõ |
| T01-06 | 1 tuần 3 | Rà soát schema, chứng minh 3NF, ERD/từ điển PostgreSQL | T01-01, các vấn đề D | BE | Kiểu dữ liệu/ràng buộc/index và vấn đề đã xử lý |
| T01-07 | 1 tuần 3 | Viết và thử DDL/migration/seed | T01-06, cho phép bước triển khai | BE | Tạo DB sạch không lỗi; không dùng schema tự sinh làm bằng chứng |
| T01-08 | 1 tuần 3 | Vẽ Class, Sequence cho báo hỏng/sửa chữa và refresh token nếu chọn | T01-02, T01-05 | BE + FE/QA | 2–3 luồng có xử lý ngoại lệ |
| T01-09 | 1 tuần 3 | Viết OpenAPI 3.0 và thống nhất vị trí file | T01-02, Q-14 | BA + BE | Validate spec, Swagger UI hiển thị đúng |
| T01-10 | 1 tuần 3 | Dựng khung Gateway/routing mock theo phương án đã duyệt | Q-04, T01-09, cho phép triển khai | BE | Endpoint/mock và lỗi phù hợp hợp đồng; FE thử gọi |
| T01-11 | 1 tuần 3 | Wireframe/UI Flow và kế hoạch test | T01-02, T01-09 | FE/QA | Luồng màn hình, trạng thái tải/rỗng/lỗi, test theo Story |
| T01-12 | 1 tuần 3 | Kiểm tra checklist cuối tuần 3 và CI | T01-04–T01-11 | Cả nhóm | Danh mục sản phẩm, kết quả kiểm tra, phần thiếu |
| T02-01 | 2 | US-01–US-03 xác thực, tài khoản và quyền | Hợp đồng auth/schema đã chốt | BE + FE/QA | Tạo/login/logout/lock; test quyền và token |
| T02-02 | 2 | US-04–US-05 khoa phòng và danh mục | Schema, auth, API | BE + FE/QA | Nhập danh mục dùng được và ràng buộc đúng |
| T02-03 | 2 | US-06–US-08 hồ sơ, tìm kiếm và phụ trách | T02-01, T02-02 | BE + FE/QA | Demo thêm/tìm/gán; kiểm tra trùng mã và phạm vi khoa |
| T02-04 | 2 | Review, test, cập nhật RTM/SRS và Retro | T02-01–T02-03 | Cả nhóm | Demo + báo cáo test thực tế |
| T03-01 | 3 | US-09–US-10 báo sự cố và tiếp nhận | Thiết bị, quyền, Q-07 | BE + FE/QA | Tạo/tiếp nhận hợp lệ; test vượt quyền/đua cập nhật |
| T03-02 | 3 | US-11 kết thúc sửa chữa | T03-01, Q-07, D-04/D-05 | BE + FE/QA | Chi phí/thời gian/trạng thái nhất quán, rollback khi lỗi |
| T03-03 | 3 | US-12 lịch sử và demo xuyên suốt | T03-02 | FE/QA + BE | Xem lịch sử, test tích hợp, demo có thể lặp lại |
| T03-04 | 3 | Review/Retro và cập nhật tài liệu | T03-01–T03-03 | Cả nhóm | RTM/test report và nợ kỹ thuật |
| T04-01 | 4 | Test tích hợp/quyền/UI/NFR và sửa lỗi | MVP đã chạy | FE/QA + BE | Kết quả, môi trường, coverage đo thực tế |
| T04-02 | 4 | Thử cài từ đầu, seed demo, hướng dẫn triển khai/sử dụng | T04-01 | BE + FE/QA | Một người khác làm theo hướng dẫn và chạy được |
| T04-03 | 4 | Hoàn thiện báo cáo, SRS, RTM, đóng góp và demo | T04-01, T04-02 | BA + cả nhóm | Gói bàn giao khớp sản phẩm thực tế |

## Công việc bổ sung để đủ phạm vi

Các mã mới nối tiếp danh sách hiện có, chưa có ngày hoàn thành cam kết. BE cung cấp API/DB và kết quả test, FE cung cấp màn hình/tích hợp, người báo cáo cập nhật mô tả và bằng chứng; cả ba cùng demo lại.

| Mã | Nhóm việc | Story | Phụ thuộc chính | Điều kiện hoàn thành |
|---|---|---|---|---|
| T05-01 | Bảo hành, bảo trì và kiểm định | US-13–US-16 | Hồ sơ thiết bị, lịch/người thực hiện và kết quả | UI/API/DB + test ngày/quyền/liên kết và tài liệu |
| T05-02 | Điều chuyển, dự án, mua sắm, kiểm kê, thanh lý | US-17–US-21 | Quy trình duyệt và schema chi tiết kiểm kê | Giao dịch/trạng thái, lịch sử và test theo Story |
| T05-03 | Danh mục kho, nhập/tồn, cấp phát | US-22–US-24 | Đơn vị, mô hình kho và ledger | Đối chiếu nhập–xuất–tồn, chống âm và test cạnh tranh |
| T05-04 | NCC/lĩnh vực, CRUD danh mục | US-25–US-26 | Quan hệ dữ liệu và chính sách khóa/xóa | Form/API đầy đủ, không phá dữ liệu tham chiếu |
| T05-05 | Quản lý phiên, vai trò/quyền, cơ cấu khoa theo thời kỳ | US-27–US-29 | Hợp đồng auth, ma trận quyền và thời kỳ nhân sự | Test thu hồi/vượt quyền/chu kỳ khoa và lịch sử |
| T05-06 | Nghiệm thu đủ 7 phân hệ và cập nhật bàn giao | Toàn backlog | T05-01–T05-05 cùng các đợt đầu | RTM, test report, hướng dẫn và báo cáo khớp ứng dụng |

## Phân công đã xác nhận và RACI đề xuất

Nhóm 3 người và phân công chuyên trách do người dùng xác nhận ngày 18/10. Tên/MSV chưa cung cấp. PO/SM và trách nhiệm cuối trong RACI dưới đây vẫn là đề xuất nội bộ, không mặc định đã được nhóm phân công chính thức.

| Hoạt động | Người phụ trách báo cáo | Người dùng phụ trách backend | Thành viên frontend |
|---|---|---|---|
| Phạm vi, SRS, RTM | A/R | C | C |
| Kiến trúc/API | A | R | C |
| Schema và backend | A | R | C |
| Giao diện | A | C | R |
| Kế hoạch và thực thi test | A | R với test backend | R với test UI/nghiệm thu |
| Theo dõi Sprint | A | R | C |
| Báo cáo bàn giao | A/R | R phần kỹ thuật | R phần UI/test |

A: chịu trách nhiệm cuối; R: thực hiện; C: tham vấn. Thành viên tham gia review chéo phần của người khác. Đại diện khách hàng/giảng viên là bên tham vấn nghiệm thu, không tự gán họ làm PO trong nhóm.

## Definition of Ready đề xuất

- Story có giá trị, quyền người dùng, ranh giới dữ liệu và Gherkin rõ.
- Mã FR/US/UC/TC đã được gắn; phụ thuộc và câu hỏi ảnh hưởng đã xử lý.
- Có API/schema/wireframe đủ để thực hiện; Story hoàn thành được trong một Sprint theo năng lực thực tế.
- Có người phụ trách, người review, tiêu chí chứng minh hoàn thành.

## Definition of Done đề xuất

- Đáp ứng các tiêu chí nghiệm thu đã duyệt, kể cả lỗi và quyền tại backend.
- Kiểm tra phù hợp đã chạy; lưu kết quả thật, không nhận test chưa chạy là đạt.
- Không còn lỗi nghiêm trọng ngăn demo; lỗi còn lại được ghi nhận và quyết định xử lý.
- API, migration và giao diện nhất quán; SRS/RTM và tài liệu chạy được cập nhật.
- Có review chéo và demo; kết quả AI đã được người thật kiểm chứng.

Đối với công việc chỉ viết tài liệu ở lượt này: hoàn thành khi nội dung có nguồn, phân biệt đề xuất, liên kết hợp lệ và tự rà soát. DoD của ứng dụng ở trên chỉ áp dụng khi bắt đầu triển khai.

Đợt 04/12/2026 bổ sung góc nhìn cho người duyệt mua sắm theo US-19. Phạm vi gồm nhập loại máy và số lượng theo khoa, biểu đồ dự toán chờ duyệt, đối chiếu thiết bị và xét từng phiếu.

Ngày 04/12/2026 bổ sung hai biểu đồ hiện trạng thiết bị vào US-07. Bản local dùng để kiểm tra thao tác so sánh các khoa, chọn khoa và đọc tỷ lệ từng trạng thái theo loại thiết bị.

Đợt 1 local theo yêu cầu nhóm gồm tạm ngừng máy kiểm định không đạt, tiếp tục sửa cùng phiếu, phân trang lịch và thống nhất số liệu tổng quan. Kiểm tra trên PostgreSQL tạm và trình duyệt trước khi nhóm thử local. Đợt 2 chưa triển khai.

## Đợt 2 trên bản local

Nâng cấp V10 giữ hồ sơ cũ, bổ sung kiểm soát bàn giao và duyệt phiếu, thống kê giờ máy và chi phí, khóa lô thu hồi, kết luận kiểm kê. Kiểm tra trên PostgreSQL tạm và Edge trước khi mở bản local cho nhóm trải nghiệm. [Kết quả](testing/nghiep-vu-0.2.md). Việc triển khai online chờ quyết định riêng.

## Phân quyền và phê duyệt trên bản local

Chuyển phiếu đang chờ, kiểm tra thẩm quyền ở API, cập nhật giao diện năm vai trò, kiểm thử luồng mua sắm và thanh lý. [Mô hình V11](15-phan-quyen-va-phe-duyet.md).
