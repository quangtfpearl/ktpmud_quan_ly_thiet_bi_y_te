# Yêu cầu môn học và sản phẩm bàn giao

Nguồn: SRC-01 theo quy ước trong [README](README.md). Tài liệu này tổng hợp yêu cầu được nêu trong file Word; không xác nhận đây là phiên bản yêu cầu mới nhất của môn học.

Cập nhật 18/10: người dùng chọn đủ phạm vi theo nguồn và nộp bản mềm Word tối 19/10; báo cáo quá trình tuần sau, demo là mục tiêu điểm cộng theo người dùng. API Gateway được hoãn quyết định, nên COURSE-10 và mục checklist tương ứng vẫn phải ghi chưa đáp ứng nếu chưa có sản phẩm. Không tự đánh dấu toàn bộ checklist hoàn thành chỉ vì đã tổng hợp thành báo cáo.

## Yêu cầu về cách thực hiện

| Mã | Yêu cầu từ SRC-01 | Cách chuẩn bị và bằng chứng cần có |
|---|---|---|
| COURSE-01 | Chọn SDLC có luận cứ, tổ chức Agile/Scrum hoặc mô hình phù hợp | Giải thích lựa chọn, vai trò PO/SM/Dev, backlog, lịch Sprint, RACI, DoR/DoD |
| COURSE-02 | Nhận diện rủi ro, quản lý nợ kỹ thuật, sử dụng AI có trách nhiệm | Sổ rủi ro, nợ kỹ thuật, ghi nhận AI và người kiểm chứng |
| COURSE-03 | Phân biệt yêu cầu nghiệp vụ, người dùng, FR và NFR | SRS có mã và nguồn; NFR có phương pháp đo, không tự đặt mục tiêu thành cam kết |
| COURSE-04 | User Story theo INVEST, Acceptance Criteria bằng Gherkin BDD | Backlog cho mọi tính năng đã chọn; luồng đúng, ngoại lệ và quyền hạn |
| COURSE-05 | SRS theo cấu trúc IEEE 830 / ISO/IEC/IEEE 29148; RTM | Mục lục thích hợp, truy vết từ mục tiêu đến thiết kế và ca kiểm thử |
| COURSE-06 | DFD Context/Level 0 và Level 1 | Ranh giới, tác nhân, tiến trình, kho dữ liệu, dòng dữ liệu cân bằng |
| COURSE-07 | Use Case tổng thể/phân rã, bảng đặc tả, Activity Diagram | Tác nhân, luồng chính/phụ/ngoại lệ; Activity cho quy trình phức tạp |
| COURSE-08 | C4 C1/C2 và thiết kế CSDL đạt 3NF | Người dùng/hệ thống ngoài, container/giao thức, ERD, từ điển dữ liệu; chứng minh chuẩn hóa |
| COURSE-09 | UML Class và Sequence cho 2–3 luồng phức tạp | Thuộc tính, phương thức, quan hệ; trình tự xử lý và lỗi |
| COURSE-10 | DDL/migrations, OpenAPI 3.0, khung API Gateway trả mock/stub | Kiểm tra schema có thể tạo tự động; API spec hiển thị trên Swagger UI; khung routing |
| COURSE-11 | Git, cộng tác, bảng công việc và CI | Commit history, PR/review, board; CI kiểm tra code, schema/tài liệu |
| COURSE-12 | Unit, functional/integration test và nghiệm thu | Test Plan, Test Execution Report, coverage đo thực tế, RTM có trạng thái |
| COURSE-13 | Đóng gói và chuyển giao | SRS hoàn chỉnh, hướng dẫn triển khai/sử dụng, Sprint Review/Retrospective |

INVEST: Independent, Negotiable, Valuable, Estimable, Small, Testable. Các Story dự thảo có phụ thuộc chuẩn bị dữ liệu; cần tách tiếp nếu vượt khả năng hoàn thành trong một Sprint.

## Sản phẩm theo quy trình 10 bước

Các đường dẫn bên dưới là đích dự kiến, không phải tuyên bố các file đã tồn tại.

| Bước | Sản phẩm SRC-01 nêu | Đích dự kiến | Hiện trạng |
|---|---|---|---|
| 1 | Project Charter/Concept Paper, Stakeholders | `docs/project-charter.md` | Bối cảnh và vai trò mới ở mức đề xuất trong SRS/MVP; chưa khảo sát |
| 2 | Báo cáo As-Is, Benchmark/Gap Matrix | `docs/survey.md` | Chưa có bằng chứng khảo sát hoặc so sánh giải pháp |
| 3 | Roadmap/Sprint Schedule, RACI, DoR/DoD | `docs/03-ke-hoach-sprint.md` | Đã biết phân công 3 người và mốc Word 19/10; lịch sản phẩm cuối còn thiếu |
| 4 | To-Be Workflow, C4 C1 | `docs/architecture/` | Luồng demo và C1 sơ bộ; chưa có Activity/ảnh xuất |
| 5 | SRS dự thảo, RTM, DFD 0/1 | `docs/SRS_v1.0.md`, `docs/RTM.md`, `docs/architecture/` | SRS/RTM dự thảo; DFD chưa thực hiện |
| 6 | Use Case Diagram/đặc tả, Backlog, Gherkin | `docs/04-product-backlog.md`, `docs/use-cases.md` | Backlog/Gherkin đã mở sang đủ 7 phân hệ; mới có 3 bảng UC mẫu; sơ đồ và đặc tả còn thiếu |
| 7 | C4 C2, ERD, Data Dictionary | `docs/architecture/`, `docs/database/` | C2 sơ bộ và rà soát dữ liệu; chưa có ERD/từ điển PostgreSQL đã duyệt |
| 8 | Repository và Kanban/Sprint Backlog | Mã nguồn + board do nhóm chọn | Chưa tạo repository hoặc ứng dụng; đã có danh sách công việc |
| 9 | Test Plan, Test Report, test scripts, RTM hoàn thiện | `docs/testing/`, bộ test trong ứng dụng | Chỉ có kế hoạch và mã ca thử dự kiến; chưa chạy |
| 10 | SRS cuối, Deployment Guide, User Manual, Review/Retro | `docs/` | Chưa thực hiện |

## Mốc cuối tuần 3 trong tài liệu

SRC-01 đặt Sprint 1 vào tuần 2–3. Lịch ở đây là tuần của môn học, chưa ánh xạ sang ngày tháng của nhóm.

- [ ] `docs/SRS_v1.0.md` hoàn chỉnh phần FR, NFR, Use Case và được rà soát.
- [ ] C4 C1/C2, DFD và UML Class có file nguồn và ảnh trong `docs/architecture/`.
- [ ] ERD/từ điển dữ liệu, ràng buộc PK/FK/index/check; có căn cứ đánh giá 3NF.
- [ ] Sequence Diagram cho 2–3 luồng nghiệp vụ phức tạp.
- [ ] User Stories, Gherkin, RTM bao phủ mọi yêu cầu nghiệp vụ đã chọn.
- [ ] DDL/migration tạo bảng tự động không lỗi, dữ liệu mẫu theo kế hoạch.
- [ ] OpenAPI 3.0 hợp lệ, hiển thị trên Swagger UI.
- [ ] Khung API Gateway/routing trả mock hoặc stub cho frontend.
- [ ] CI từ Sprint 0 còn hoạt động và kiểm tra theo checklist môn học.
- [ ] Phân công, đóng góp và tài liệu khảo sát được cập nhật.

Hiện chưa đánh dấu hoàn thành các mục này. Việc tạo tài liệu chuẩn bị không thay cho việc nghiệm thu sản phẩm kỹ thuật.

## Những điểm trong nguồn cần làm rõ

1. OpenAPI được chỉ định tại `docs/api/openapi.yaml` ở phần công việc, nhưng checklist ghi thư mục `api/`. Đề xuất chọn `docs/api/openapi.yaml` làm nguồn duy nhất và hỏi lại cách nộp; không tạo hai bản dễ lệch. Q-14.
2. C2 liệt kê mobile, gateway, backend services, Redis, RabbitMQ và dịch vụ ngoài. Chưa rõ phải hiện thực tất cả hay chỉ vẽ các thành phần phù hợp đề tài. Q-04.
3. Bảng phân công trong nguồn là gợi ý; nhóm thực tế đã xác nhận có 3 người ngày 18/10, chia báo cáo/backend/frontend. Tên/MSV và đóng góp chưa có. Q-01.
4. Các ví dụ NFR bị thiếu con số trong file; không có mức phản hồi/độ sẵn sàng cụ thể để sao chép. Ví dụ AES-256 không tự trở thành yêu cầu cho mọi trường dữ liệu. Q-08.
5. SRC-01 nói RTM liên kết 1–1. Trong thực tế một mục tiêu có thể cần nhiều Story; bản RTM dùng từng hàng để ghi rõ quan hệ, không ép các thực thể vào một ánh xạ sai. Cần xác nhận mẫu bảng giảng viên yêu cầu. Q-14.
