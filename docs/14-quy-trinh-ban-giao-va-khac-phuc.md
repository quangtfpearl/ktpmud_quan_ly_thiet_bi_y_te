# Nghiệm thu sau sửa chữa và theo dõi khắc phục

Ngày 02/12/2026. Bản triển khai phục vụ đồ án trong phạm vi bảy phân hệ. Thẩm quyền nghiệm thu, người đại diện nhận máy và điều kiện chuyên môn để vận hành lại cần được đơn vị sử dụng xác nhận trong Q-05, Q-07 và Q-16.

## Cơ sở đối chiếu

- Bệnh viện Đa khoa số 1 tỉnh Lào Cai mô tả bước kiểm tra kỹ thuật và nghiệm thu sau sửa chữa. [Quy trình bảo dưỡng, sửa chữa](https://benhviendakhoaso1.laocai.gov.vn/quy-trinh-bao-duong-sua-chua-thiet-bi-y-te/)
- Bệnh viện Bệnh Nhiệt đới Trung ương có biểu mẫu giao nhận và sổ sửa chữa. Tài liệu QT.01.VTYT được ban hành năm 2016. [Quy trình quản lý máy móc thiết bị y tế](https://benhnhietdoi.vn/UploadFiles/2018/12/20/QT.01.VTYT.pdf)
- RDaSH giao người phụ trách theo dõi hạn bảo dưỡng và báo cáo thiết bị quá hạn. [Medical devices management policy, mục 11.8.7](https://www.rdash.nhs.uk/policies/medical-devices-management-policy/)

## US-11 và US-12 · Nghiệm thu và giao lại máy

| Thao tác | Điều kiện trên web | Kết quả |
|---|---|---|
| Ghi kết quả sửa | Kỹ thuật viên đang phụ trách hoặc quản trị viên có quyền xử lý | Phục hồi chuyển sang chờ nghiệm thu. Chưa phục hồi giữ máy hỏng và theo dõi trên cùng phiếu đến lần tiếp theo, trừ khi kết luận không thể sửa |
| Nghiệm thu | Có quyền REPAIR_REVIEW, độc lập với người tiếp nhận sửa và người ghi kết quả | Đạt chuyển sang chờ khoa nhận. Không đạt bắt buộc ghi nhận xét và trả lại hàng chờ sửa trên cùng phiếu |
| Khoa xác nhận đã nhận | Có quyền REPAIR_RECEIVE và đang công tác tại khoa quản lý thiết bị | Khi các việc khắc phục đã đóng, thiết bị trở về trạng thái đang sử dụng. Hệ thống lưu người và thời điểm nhận |

Trong cấu hình mẫu, quản lý có quyền nghiệm thu. Nhân viên khoa có quyền nhận lại máy. Phiếu dùng phiên bản để phát hiện thao tác cũ. Từng lần sửa, chi phí, nhận xét nghiệm thu và lần bàn giao xem được trong lịch sử. Phiếu đã đóng trước khi nâng cấp giữ nguyên kết quả lịch sử.

## Bảo trì và kiểm định · Theo dõi đến khi có kết quả kiểm tra lại

Một kết quả không đạt tạo việc khắc phục trong cùng giao dịch. Danh sách theo khoa cho biết mã máy, nguyên nhân, người phụ trách và hạn. Người có CARE_WRITE nhận việc với hạn xử lý. Người tiếp ca có quyền này có thể nhận lại trách nhiệm. Hệ thống lưu sự kiện mỗi lần nhận.

Để đóng việc, người đang phụ trách ghi nội dung khắc phục. Hệ thống đối chiếu kết quả mới nhất sau lần không đạt, cùng kế hoạch bảo trì hoặc cùng thiết bị kiểm định, rồi lưu mã bằng chứng đạt. Mỗi lần không đạt mới vẫn có hồ sơ riêng. Việc còn mở được ưu tiên trên danh sách và hiện trên hồ sơ thiết bị. Nếu thiết bị đã thanh lý, danh sách hiển thị tình trạng thanh lý.

Khi nâng cấp, V5 đưa kết quả gần nhất còn không đạt của mỗi kế hoạch bảo trì và mỗi thiết bị kiểm định chưa thanh lý vào danh sách. Các kết quả quá khứ vẫn giữ trong nhật ký. Ngày nhận việc, hạn hoàn thành và người phụ trách chỉ được ghi khi có thao tác thực tế.

## US-17 · Điều chuyển giữa hai khoa

Quản lý duyệt phiếu, hệ thống giữ khoa quản lý và người phụ trách cũ trong thời gian chờ giao nhận. Nhân viên khoa đích xem được phiếu đến và xác nhận nhận máy hoặc từ chối kèm lý do. Khi nhận thành công, máy đổi khoa và phân công cũ kết thúc trong cùng giao dịch. Nếu máy phát sinh yêu cầu sửa chữa trong thời gian chờ, phải hoàn tất sửa chữa trước khi nhận. Vai trò mẫu cấp ASSET_RECEIVE cho nhân viên thuộc khoa đích. Phiếu DA_DUYET có từ trước khi nâng cấp đã đổi khoa và giữ nguyên theo quy trình cũ.

Ngày điều chuyển có hiệu lực từ 00:00 giờ Việt Nam (`Asia/Ho_Chi_Minh`). Khi duyệt, backend so sánh ngày ghi trên phiếu với ngày hiện tại tại Việt Nam. Dữ liệu hiện có tiếp tục mã hóa ngày của phiếu bằng mốc 00:00 UTC để giữ tương thích với hồ sơ và API.

## Các phần tiếp theo cần đối chiếu

Nhóm đã chọn quản lý vật tư theo lô. Tại **Kho vật tư**, phiếu nhập nhận số lô và hạn dùng theo nhãn. Vật tư đang có số dư theo cách cũ tiếp tục nhập và cấp như trước. Lô đầu tiên được mở khi số dư cũ bằng 0, hoặc dùng mã vật tư riêng cho hàng theo lô. Mỗi lần nhập tiếp theo của mã đã theo lô cần có đủ hai trường. Hai lần nhập cùng mã vật tư và số lô phải cùng hạn dùng.

Phiếu cấp lấy từ lô còn hạn có ngày hết hạn gần nhất, có thể tách số lượng qua nhiều lô. Ngày cuối trên nhãn vẫn còn hiệu lực theo giờ Việt Nam. Nếu số lượng đủ điều kiện cấp thấp hơn yêu cầu, toàn bộ phiếu bị từ chối. Tab **Tồn theo lô** hiển thị hạn dùng và số dư từng lô. Tab **Truy xuất lô** tra số lô để xem chứng từ, khoa hoặc thiết bị nhận và số lượng từng lần.

| Quy trình | Khoảng trống cần xử lý | Vấn đề cần hỏi cơ sở sử dụng |
|---|---|---|
| Mượn và trả giữa các khoa | Quản lý khoa sở hữu, khoa đang giữ và hạn trả | Thiết bị nào được mượn, ai xử lý thất lạc hoặc quá hạn |
| Kho vật tư tiêu hao | Đối chiếu dữ liệu cũ trước khi chuyển sang theo dõi lô | Loại vật tư quản lý lô, hồ sơ kiểm kê số dư cũ và quy trình thu hồi/hủy hàng hết hạn |

API nghiệp vụ đi qua Gateway hiện có. Flyway V4, V5 và V6 nâng cấp cơ sở dữ liệu theo thứ tự. Bằng chứng kiểm thử tích hợp nằm trong BackendIntegrationTest. Các luồng giao diện nằm trong frontend/tests/e2e/demo.spec.js và workspace.spec.js.

## Đợt 1 · Tạm ngừng máy, hẹn sửa và theo dõi lịch

**Kiểm định.** Khi có việc khắc phục do kiểm định không đạt còn mở, máy chưa thanh lý hiển thị “Tạm ngừng sử dụng”. Hệ thống chặn lập, duyệt và xác nhận nhận điều chuyển. Người nhận vẫn có thể từ chối có lý do. Báo hỏng và sửa chữa vẫn thực hiện được. Người phụ trách cần ghi nhận kiểm định lại đạt và đóng từng việc theo quy tắc hiện hành. Khi hết việc kiểm định mở, máy hiển thị lại trạng thái nghiệp vụ gốc. Máy còn hỏng hoặc chờ bàn giao không tự trở lại sử dụng. Quá hạn và không đạt là hai tình huống khác nhau.

**Chưa phục hồi.** Kỹ thuật viên ghi lý do, chi phí, hướng xử lý và ngày hẹn từ hôm nay theo giờ Việt Nam. Hệ thống giữ lần sửa và người phụ trách. Người có quyền xử lý có thể tiếp tục trên phiếu đó, kể cả khi đổi ca. Ba lựa chọn chờ gồm linh kiện, đơn vị ngoài và xử lý tiếp. Kết luận “Không thể sửa” đóng phiếu kỹ thuật kèm lý do, máy vẫn hỏng. Việc thanh lý cần phiếu riêng. Các phiếu lịch sử đã đóng giữ nguyên.

**Lịch.** Màn hình Bảo hành / bảo trì → Lịch cần theo dõi phân trang 20 dòng, cho lọc theo nghiệp vụ và thời gian. Mặc định gồm cả quá hạn, hôm nay và 30 ngày tới. Bộ lọc 7 hoặc 30 ngày tới bắt đầu từ ngày mai, tính hết ngày cuối theo giờ Việt Nam.

**Tổng quan.** Thẻ tổng và biểu đồ dùng cùng dữ liệu theo phạm vi khoa, bỏ máy đã thanh lý và chỉ tính mỗi máy một lần. Số máy chưa sử dụng nằm trong tổng. Bộ lọc loại chỉ áp dụng cho phần so sánh khoa. Các phiếu mua đối chiếu riêng máy đang sử dụng, tạm ngừng và hỏng hoặc bảo trì. Hồ sơ thanh lý vẫn tra được trong danh sách thiết bị.

Các lựa chọn trên áp dụng cho bản đồ án local. Quyền chuyên môn đưa máy trở lại vận hành cần xác nhận với cơ sở theo Q-05, Q-07 và Q-16.

## Đợt 2 · Từ tiếp nhận máy mới đến theo dõi sử dụng

Một máy mới được ghi nhận ở trạng thái chưa sử dụng. Trong **Thiết bị y tế → Chi tiết**, người có quyền quản lý tài sản khác người tạo có thể trả hồ sơ kèm lý do hoặc nghiệm thu. Khi nghiệm thu đạt cần số biên bản, nhận xét, xác nhận kiểm tra hồ sơ, chạy thử và lựa chọn yêu cầu kiểm định. Nếu cần kiểm định, hệ thống đối chiếu chứng nhận đạt của đúng máy. Sau nghiệm thu, thành viên của khoa có quyền nhận tài sản xác nhận bàn giao và hướng dẫn sử dụng. Hệ thống kiểm tra lại điều kiện tại thời điểm nhận rồi mới chuyển máy sang đang sử dụng. Máy cũ giữ nguyên trạng thái.

**Nhật ký sử dụng** lưu giờ thực tế và dự kiến theo ngày Việt Nam cho máy đang sử dụng. Nhân viên nhận máy thuộc khoa hoặc người quản lý tài sản được ghi một lần mỗi ngày cho từng máy. Mỗi giá trị tối đa 24 giờ, giờ dự kiến phải lớn hơn 0. Không cho ghi ngày tương lai.

Trong **Tổng quan → Chi phí sửa chữa**, chọn kỳ 7, 30, 90 hoặc 365 ngày rồi chọn khoa để xem từng máy. Biểu đồ hiển thị tổng tiền và số lần sửa đã ghi kết quả theo khoa tại thời điểm ghi. Khoản cũ thiếu thông tin khoa nằm trong nhóm “Chưa xác định khoa”. Giờ máy vẫn được lưu trong nhật ký từng thiết bị.

### Phê duyệt, thu hồi lô và kiểm kê

- Với mua sắm, điều chuyển và thanh lý, áp dụng [phân quyền V11](15-phan-quyen-va-phe-duyet.md).
- Tại danh sách lô, **Thu hồi lô** cần số thông báo và lý do. Phần còn lại bị khóa ngay. Vào **Truy xuất lô → Đối chiếu thu hồi** để ghi số thu về và giải thích phần chưa thu hồi theo từng lần cấp. Hàng thu về được cách ly. Số dư dùng được không tự tăng.
- Sau khi đóng đợt, mở **Kiểm kê → Kết quả từng thiết bị → Xử lý chênh lệch** cho máy thiếu, sai khoa hoặc sai trạng thái. Lưu kết luận một lần kèm số phiếu, nội dung và người xử lý. Giữ kết quả gốc. Thao tác điều chuyển hoặc báo hỏng thực hiện qua luồng nghiệp vụ tương ứng.
