# Nghiệm thu sau sửa chữa và theo dõi khắc phục

Ngày 02/12/2026. Bản triển khai phục vụ đồ án trong phạm vi bảy phân hệ. Thẩm quyền nghiệm thu, người đại diện nhận máy và điều kiện chuyên môn để vận hành lại cần được đơn vị sử dụng xác nhận trong Q-05, Q-07 và Q-16.

## Cơ sở đối chiếu

- Bệnh viện Đa khoa số 1 tỉnh Lào Cai mô tả bước kiểm tra kỹ thuật và nghiệm thu sau sửa chữa. [Quy trình bảo dưỡng, sửa chữa](https://benhviendakhoaso1.laocai.gov.vn/quy-trinh-bao-duong-sua-chua-thiet-bi-y-te/)
- Bệnh viện Bệnh Nhiệt đới Trung ương có biểu mẫu giao nhận và sổ sửa chữa. Tài liệu QT.01.VTYT được ban hành năm 2016. [Quy trình quản lý máy móc thiết bị y tế](https://benhnhietdoi.vn/UploadFiles/2018/12/20/QT.01.VTYT.pdf)
- RDaSH giao người phụ trách theo dõi hạn bảo dưỡng và báo cáo thiết bị quá hạn. [Medical devices management policy, mục 11.8.7](https://www.rdash.nhs.uk/policies/medical-devices-management-policy/)

## US-11 và US-12 · Nghiệm thu và giao lại máy

| Thao tác | Điều kiện trên web | Kết quả |
|---|---|---|
| Ghi kết quả sửa | Kỹ thuật viên đang phụ trách hoặc quản trị viên có quyền xử lý | Phục hồi chuyển sang chờ nghiệm thu. Chưa phục hồi kết thúc lần xử lý và giữ trạng thái hỏng |
| Nghiệm thu | Có quyền REPAIR_REVIEW, độc lập với người tiếp nhận sửa và người ghi kết quả | Đạt chuyển sang chờ khoa nhận. Không đạt bắt buộc ghi nhận xét và trả lại hàng chờ sửa trên cùng phiếu |
| Khoa xác nhận đã nhận | Có quyền REPAIR_RECEIVE và đang công tác tại khoa quản lý thiết bị | Khi các việc khắc phục đã đóng, thiết bị trở về trạng thái đang sử dụng. Hệ thống lưu người và thời điểm nhận |

Trong cấu hình mẫu, quản lý hoặc quản trị viên có quyền nghiệm thu. Nhân viên khoa có quyền nhận lại máy. Một quản trị viên muốn nhận máy cũng phải thuộc khoa nhận. Phiếu dùng phiên bản để phát hiện thao tác cũ. Từng lần sửa, chi phí, nhận xét nghiệm thu và lần bàn giao xem được trong lịch sử. Phiếu đã đóng trước khi nâng cấp giữ nguyên kết quả lịch sử.

## Bảo trì và kiểm định · Theo dõi đến khi có kết quả kiểm tra lại

Một kết quả không đạt tạo việc khắc phục trong cùng giao dịch. Danh sách theo khoa cho biết mã máy, nguyên nhân, người phụ trách và hạn. Người có CARE_WRITE nhận việc với hạn xử lý. Người tiếp ca có quyền này có thể nhận lại trách nhiệm. Hệ thống lưu sự kiện mỗi lần nhận.

Để đóng việc, người đang phụ trách ghi nội dung khắc phục. Hệ thống đối chiếu kết quả mới nhất sau lần không đạt, cùng kế hoạch bảo trì hoặc cùng thiết bị kiểm định, rồi lưu mã bằng chứng đạt. Mỗi lần không đạt mới vẫn có hồ sơ riêng. Việc còn mở được ưu tiên trên danh sách và hiện trên hồ sơ thiết bị. Nếu thiết bị đã thanh lý, danh sách hiển thị tình trạng thanh lý.

Khi nâng cấp, V5 đưa kết quả gần nhất còn không đạt của mỗi kế hoạch bảo trì và mỗi thiết bị kiểm định chưa thanh lý vào danh sách. Các kết quả quá khứ vẫn giữ trong nhật ký. Ngày nhận việc, hạn hoàn thành và người phụ trách chỉ được ghi khi có thao tác thực tế.

## US-17 · Điều chuyển giữa hai khoa

Quản lý duyệt phiếu, hệ thống giữ khoa quản lý và người phụ trách cũ trong thời gian chờ giao nhận. Nhân viên khoa đích xem được phiếu đến và xác nhận nhận máy hoặc từ chối kèm lý do. Khi nhận thành công, máy đổi khoa và phân công cũ kết thúc trong cùng giao dịch. Nếu máy phát sinh yêu cầu sửa chữa trong thời gian chờ, phải hoàn tất sửa chữa trước khi nhận. Vai trò mẫu cấp ASSET_RECEIVE cho nhân viên khoa và quản trị viên, mọi người nhận đều cần thuộc khoa đích. Phiếu DA_DUYET có từ trước khi nâng cấp đã đổi khoa và giữ nguyên theo quy trình cũ.

Ngày điều chuyển có hiệu lực từ 00:00 giờ Việt Nam (`Asia/Ho_Chi_Minh`). Khi duyệt, backend so sánh ngày ghi trên phiếu với ngày hiện tại tại Việt Nam. Dữ liệu hiện có tiếp tục mã hóa ngày của phiếu bằng mốc 00:00 UTC để giữ tương thích với hồ sơ và API.

## Các phần tiếp theo cần đối chiếu

Nhóm đã chọn quản lý vật tư theo lô. Tại **Kho vật tư**, phiếu nhập nhận số lô và hạn dùng theo nhãn. Vật tư đang có số dư theo cách cũ tiếp tục nhập và cấp như trước. Lô đầu tiên được mở khi số dư cũ bằng 0, hoặc dùng mã vật tư riêng cho hàng theo lô. Mỗi lần nhập tiếp theo của mã đã theo lô cần có đủ hai trường. Hai lần nhập cùng mã vật tư và số lô phải cùng hạn dùng.

Phiếu cấp lấy từ lô còn hạn có ngày hết hạn gần nhất, có thể tách số lượng qua nhiều lô. Ngày cuối trên nhãn vẫn còn hiệu lực theo giờ Việt Nam. Nếu số lượng đủ điều kiện cấp thấp hơn yêu cầu, toàn bộ phiếu bị từ chối. Tab **Tồn theo lô** hiển thị hạn dùng và số dư từng lô. Tab **Truy xuất lô** tra số lô để xem chứng từ, khoa hoặc thiết bị nhận và số lượng từng lần.

| Quy trình | Khoảng trống cần xử lý | Vấn đề cần hỏi cơ sở sử dụng |
|---|---|---|
| Mượn và trả giữa các khoa | Quản lý khoa sở hữu, khoa đang giữ và hạn trả | Thiết bị nào được mượn, ai xử lý thất lạc hoặc quá hạn |
| Kho vật tư tiêu hao | Đối chiếu dữ liệu cũ trước khi chuyển sang theo dõi lô | Loại vật tư quản lý lô, hồ sơ kiểm kê số dư cũ và quy trình thu hồi/hủy hàng hết hạn |

API nghiệp vụ đi qua Gateway hiện có. Flyway V4, V5 và V6 nâng cấp cơ sở dữ liệu theo thứ tự. Bằng chứng kiểm thử tích hợp nằm trong BackendIntegrationTest. Các luồng giao diện nằm trong frontend/tests/e2e/demo.spec.js và workspace.spec.js.
