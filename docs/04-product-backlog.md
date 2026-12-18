# Product Backlog và tiêu chí nghiệm thu

## Phạm vi V12

US-17, US-19, US-20 và US-21 ngừng áp dụng. Các mô tả điều chuyển, mua sắm, kiểm kê và thanh lý bên dưới chỉ để đối chiếu lịch sử.

### US-30. Xem lại máy đã ngừng sử dụng

Quản lý cần loại máy khỏi danh sách theo dõi mà vẫn tra được lịch sử.

- TC-59. Khi quản lý có quyền ghi chọn máy không vướng nghiệp vụ, nhập lý do và xác nhận, máy xuất hiện ở Đã xóa. Khi khôi phục đúng phiên bản, máy trở lại danh sách với lịch sử cũ.
- TC-60. Khi nhân viên khoa yêu cầu xóa, hệ thống từ chối. Khi có phiếu sửa đang mở hoặc phiên bản cũ, hệ thống báo xung đột và giữ nguyên máy.

### US-31. Nhập danh sách máy

Quản lý cần thêm nhiều máy cùng lúc để giảm nhập liệu lặp.

- TC-61. Khi người có quyền chọn tệp đúng mẫu và xác nhận, mỗi hàng tạo một máy chờ nghiệm thu.
- TC-62. Khi thiếu quyền, sai danh mục, sai định dạng hay mã trùng, không lưu bất kỳ dòng nào trong lô.

### US-32. Xuất danh sách theo phạm vi

Người đọc hồ sơ cần bảng Excel để đối chiếu danh sách máy của khoa.

- TC-63. Khi danh sách lọc có nhiều trang, tệp xuất gồm tất cả dòng phù hợp trong phạm vi đọc.
- TC-64. Khi nhân viên xuất, tệp không chứa máy ngoài khoa được giao hoặc hồ sơ đã xóa. Khi danh sách trống, nút xuất bị vô hiệu hóa.

### US-33. Tìm và chọn trong một ô

Người lập phiếu hoặc lọc danh sách cần tìm nhanh thiết bị và nhân sự theo tên, mã máy hoặc tài khoản.

- TC-65. Khi có quyền truy cập và nhập từ khóa, người dùng chọn kết quả bằng chuột hoặc phím mũi tên và Enter. Hệ thống dùng đúng ID đã chọn trong phạm vi được cấp.
- TC-66. Khi xóa lựa chọn hoặc nhập từ khóa không có kết quả, ô không giữ ID cũ. Không thể gửi biểu mẫu còn thiếu trường bắt buộc.

**Cập nhật 01/11/2026:** US-13–US-29 đã được đưa vào mã/API/UI theo [IMPL-13–22](12-hoan-thien-nghiep-vu.md). Giữ nguyên ID và các AC Given–When–Then. Việc có mã không tự xác nhận mọi TC hoặc quy tắc nghiệp vụ; xem [bằng chứng kiểm thử và giới hạn](testing/nghiep-vu-0.2.md), [RTM cập nhật](RTM.md#bằng-chứng-triển-khai-bản-02). Không thay các câu hỏi mở bằng giả định đã duyệt.

Cập nhật 18/10: phạm vi đích đủ 7 phân hệ đã được người dùng chọn; US-01–US-12 là đợt demo đầu, US-13–US-29 cho các đợt tiếp theo, không phải phần tùy chọn cắt bỏ. Lịch Sprint 2/3 ghi ở Story cũ chỉ còn nhóm công việc tham chiếu, không là lịch hiện hành. Chưa ước lượng hoặc nhận vào Sprint thực tế. Mọi vai trò/phạm vi khoa và quy tắc chuyển trạng thái bên dưới cần chốt Q-05/Q-07. Các điều kiện là hợp đồng đề xuất để review, không phải quy tắc nghiệp vụ đã khảo sát.

Mỗi Story ghi giá trị người dùng, FR, UC và hai mã ca thử dự kiến. Các Scenario dùng Gherkin. Đợt backend đầu đã có mã và 17 integration tests, đối chiếu [RTM](RTM.md) và [test report](testing/backend-dot-1.md); chưa coi mọi Story/Scenario đều đã hoàn thành. Dữ liệu demo chỉ là giả lập, không dùng thông tin bệnh nhân.

**Tiến độ giao diện demo:** US-01/02, US-06/07, US-09–US-12 đã có màn hình gọi API thật. US-03–US-05, US-08 và các US-13–US-29 chưa có UI đầy đủ. Không chuyển toàn bộ Story/Scenario sang Done: xem [phạm vi màn hình](10-frontend-demo.md) và [kiểm thử frontend](testing/frontend-dot-1.md).

## US-01 Đăng nhập

Tiến độ vận hành 19/10: có bản UI/API cùng JAR, 18 backend tests và 2 E2E được kiểm tra local theo [báo cáo đóng gói](testing/deployment-local.md). Chưa deploy thật; đây là phần hỗ trợ NFR-06 cho demo, không đóng các Story chưa có nghiệp vụ hoặc thay tiêu chí đã ghi.

Là người dùng có tài khoản, tôi muốn đăng nhập để truy cập các chức năng được cấp. FR-01; UC-01; Sprint 2; ưu tiên Must.

```gherkin
Scenario: TC-01 Đăng nhập hợp lệ
  Given tài khoản đang hoạt động và mật khẩu hợp lệ
  When người dùng đăng nhập
  Then hệ thống xác thực và cấp phiên theo phương án đã duyệt
  And người dùng thấy các chức năng thuộc quyền của mình

Scenario: TC-02 Đăng nhập bị từ chối
  Given mật khẩu sai hoặc tài khoản đã bị khóa
  When người dùng đăng nhập
  Then hệ thống từ chối và không cấp phiên
  And thông báo không tiết lộ tài khoản có tồn tại hay không
```

## US-02 Đăng xuất

Là người đã đăng nhập, tôi muốn đăng xuất để kết thúc phiên trên trình duyệt đang dùng. FR-01; UC-02; Sprint 2; Must. Phụ thuộc US-01 và hợp đồng xác thực.

```gherkin
Scenario: TC-03 Đăng xuất phiên hiện tại
  Given người dùng có phiên hợp lệ
  When người dùng đăng xuất
  Then giao diện xóa trạng thái xác thực của phiên hiện tại
  And phiên không thể được làm mới sau khi bị thu hồi

Scenario: TC-04 Làm mới bằng phiên đã thu hồi
  Given phiên đã đăng xuất và refresh token cũ nếu có
  When yêu cầu làm mới phiên được gửi
  Then hệ thống từ chối cấp phiên mới
```

Nếu dùng JWT, phải quy định riêng hiệu lực access token cũ sau logout; không coi thu hồi refresh token là tự động vô hiệu hóa mọi access token. Nếu chọn session cookie, sửa thuật ngữ trong spec/test cho khớp. Q-09.

## US-03 Cấp và quản lý tài khoản

Là quản trị viên, tôi muốn cấp tài khoản, gán vai trò và khóa tài khoản để quản lý quyền truy cập. FR-02; UC-03; Sprint 2; Must. Tách cấp/gán/khóa thành Story nhỏ hơn nếu ước lượng không vừa Sprint.

```gherkin
Scenario: TC-05 Cấp tài khoản hợp lệ
  Given quản trị viên có quyền và username/email chưa tồn tại
  When tạo tài khoản và gán một vai trò hợp lệ
  Then tài khoản và quan hệ vai trò được lưu
  And mật khẩu được lưu bằng hàm băm phù hợp, không trả về qua API

Scenario: TC-06 Tài khoản khóa hoặc thao tác vượt quyền
  Given tài khoản đã khóa hoặc người thao tác không có quyền quản trị
  When đăng nhập bằng tài khoản khóa hoặc gọi API quản lý tài khoản trái quyền
  Then yêu cầu tương ứng bị từ chối
  And không thay đổi quyền hoặc trạng thái tài khoản ngoài ý muốn
```

Ảnh hưởng việc khóa tới phiên đang có phải được bổ sung vào TC-06 sau khi chốt Q-09.

## US-04 Khoa phòng và phân công nhân sự

Là cán bộ quản lý, tôi muốn tạo/cập nhật khoa và gán nhân sự vào khoa để xác định đơn vị quản lý thiết bị. FR-03; UC-04; Sprint 2; Must. Cơ cấu nhiều tầng/lịch sử tái gia nhập thuộc US-29 của đợt tiếp theo trong phạm vi đầy đủ.

```gherkin
Scenario: TC-07 Khoa và nhân sự hợp lệ
  Given mã khoa chưa tồn tại và người dùng đã có tài khoản
  When người có quyền tạo khoa và gán người dùng vào khoa
  Then thông tin khoa và quan hệ nhân sự được lưu
  And quan hệ dùng được khi kiểm tra phạm vi dữ liệu

Scenario: TC-08 Mã khoa trùng hoặc nhân sự không tồn tại
  Given mã khoa đã tồn tại hoặc mã người dùng không hợp lệ
  When gửi thao tác tương ứng
  Then hệ thống trả lỗi phù hợp
  And không tạo bản ghi mồ côi hoặc quan hệ dở dang
```

## US-05 Tra cứu danh mục khi nhập thiết bị

Là cán bộ quản lý, tôi muốn chọn nhóm, chủng loại, đơn vị và nhà cung cấp có sẵn để nhập hồ sơ nhất quán. FR-04; UC-05; Sprint 2; Must. Đợt đầu có thể dùng danh mục demo; CRUD danh mục và NCC thuộc US-25/US-26 của phạm vi đầy đủ, tiếp tục tách khi ước lượng quá lớn.

```gherkin
Scenario: TC-09 Danh mục hợp lệ
  Given danh mục nhóm, chủng loại, đơn vị và nhà cung cấp đã có dữ liệu
  When mở màn hình nhập thiết bị
  Then hệ thống cho chọn các danh mục thuộc quan hệ hợp lệ
  And dữ liệu được lấy từ cùng nguồn với backend

Scenario: TC-10 Tham chiếu không hợp lệ
  Given client gửi mã chủng loại hoặc khoa không tồn tại
  When gửi hồ sơ thiết bị
  Then backend từ chối lưu và trả lỗi trường liên quan
  And không tạo thiết bị có tham chiếu mồ côi
```

## US-06 Thêm và chỉnh hồ sơ thiết bị

Là cán bộ quản lý, tôi muốn lưu và chỉnh hồ sơ để biết thông tin từng thiết bị. FR-05; UC-06; Sprint 2; Must. Phụ thuộc danh mục và khoa hợp lệ. Không xóa cứng thiết bị có lịch sử.

```gherkin
Scenario: TC-11 Hồ sơ hợp lệ
  Given người có quyền và mã thiết bị mới, tên, khoa, chủng loại hợp lệ
  When tạo hồ sơ rồi chỉnh một thông tin cho phép
  Then dữ liệu được lưu và đọc lại sau khi tải lại trang
  And giữ nguyên mã định danh và liên kết lịch sử

Scenario: TC-12 Mã trùng hoặc dữ liệu sai
  Given mã đã tồn tại hoặc thiếu trường bắt buộc hoặc giá trị tiền âm
  When tạo hoặc chỉnh hồ sơ
  Then hệ thống trả lỗi phù hợp
  And không ghi đè thiết bị khác hoặc lưu một phần hồ sơ
```

## US-07 Tìm và lọc thiết bị

Là người được cấp quyền, tôi muốn tìm theo mã/tên và lọc khoa/trạng thái để tra cứu nhanh. FR-06; UC-07; Sprint 2; Must.

```gherkin
Scenario: TC-13 Tìm kiếm và phân trang
  Given người dùng có phạm vi dữ liệu đã xác định và thiết bị phù hợp tồn tại
  When tìm theo mã hoặc tên và chọn bộ lọc, trang
  Then trả danh sách khớp điều kiện trong phạm vi được phép
  And phân trang có thứ tự ổn định

Scenario: TC-14 Tra cứu vượt phạm vi
  Given nhân viên khoa A không được xem thiết bị khoa B
  When truy vấn danh sách hoặc trực tiếp ID thiết bị khoa B
  Then backend không trả dữ liệu ngoài phạm vi
  And không để lộ hồ sơ qua việc thay tham số trên client
```

Không có kết quả phải hiện trạng thái rỗng, không được coi là lỗi server. HTTP 403 hay 404 cho truy cập ID ngoài phạm vi cần thống nhất trong OpenAPI.

## US-08 Gán người phụ trách

Là cán bộ quản lý, tôi muốn gán người phụ trách/vận hành để biết ai liên quan đến thiết bị. FR-07; UC-08; Sprint 2; Must.

```gherkin
Scenario: TC-15 Phân công hợp lệ
  Given thiết bị và người dùng hợp lệ, người thao tác có quyền
  When gán người phụ trách với loại quan hệ được chấp thuận
  Then quan hệ được lưu và hiển thị trong hồ sơ

Scenario: TC-16 Phân công trùng hoặc không hợp lệ
  Given quan hệ đã tồn tại hoặc người được gán không thỏa quy tắc phân công
  When gán lại hoặc gửi tham chiếu không hợp lệ
  Then hệ thống xử lý theo quy tắc đã duyệt mà không tạo quan hệ trùng
```

Điều kiện người phụ trách phải cùng khoa và có bao nhiêu người phụ trách chính thuộc Q-11; không mặc định bảng nguồn đã bảo đảm điều đó.

## US-09 Báo sự cố

Là nhân viên khoa, tôi muốn báo sự cố cho thiết bị thuộc phạm vi của mình để kỹ thuật viên tiếp nhận. FR-08; UC-09; Sprint 3; Must.

```gherkin
Scenario: TC-17 Báo sự cố hợp lệ
  Given người dùng có quyền trên thiết bị và mô tả sự cố hợp lệ
  When tạo yêu cầu sửa chữa với mức ưu tiên hợp lệ
  Then yêu cầu được lưu ở trạng thái CHO_XU_LY
  And người báo và thời gian được xác định từ phiên và máy chủ

Scenario: TC-18 Báo sự cố bị từ chối
  Given thiết bị ngoài phạm vi hoặc mô tả sự cố rỗng
  When gửi yêu cầu
  Then backend từ chối theo lỗi quyền hoặc dữ liệu tương ứng
  And không tạo yêu cầu sửa chữa
```

## US-10 Tiếp nhận sự cố

Là kỹ thuật viên, tôi muốn tiếp nhận yêu cầu chờ xử lý để bắt đầu sửa chữa. FR-09; UC-10; Sprint 3; Must. Q-07 cần xác nhận cơ chế phân công kỹ thuật viên, vì bảng nguồn chưa có trường người xử lý trong `repairs`.

```gherkin
Scenario: TC-19 Tiếp nhận hợp lệ
  Given yêu cầu ở CHO_XU_LY và người thao tác có quyền xử lý
  When tiếp nhận yêu cầu
  Then yêu cầu chuyển DANG_SUA và tạo phiếu sửa chữa liên kết đúng thiết bị
  And thay đổi liên quan được lưu trong cùng giao dịch

Scenario: TC-20 Tiếp nhận cạnh tranh
  Given hai thao tác cùng tiếp nhận một yêu cầu
  When cả hai gửi cập nhật từ trạng thái CHO_XU_LY
  Then chỉ một thao tác chuyển trạng thái thành công
  And thao tác còn lại nhận xung đột, không tạo phiếu trùng ngoài quy tắc
```

## US-11 Ghi kết quả và kết thúc sửa chữa

Là kỹ thuật viên, tôi muốn ghi nội dung, chi phí, thời gian và kết quả để khép lại việc xử lý. FR-10; UC-11; Sprint 3; Must. Kết quả sửa chữa và trạng thái thiết bị là thông tin khác nhau; cần bổ sung schema theo Q-07.

```gherkin
Scenario: TC-21 Hoàn tất sửa chữa hợp lệ
  Given yêu cầu DANG_SUA, phiếu đúng thiết bị và dữ liệu kết quả hợp lệ
  When ghi kết quả và hoàn tất xử lý
  Then lưu nội dung, chi phí và thời gian hoàn thành
  And khi phục hồi, phiếu chờ nghiệm thu độc lập rồi chờ khoa nhận lại
  And khi nghiệm thu không đạt, phiếu chờ lần sửa mới với ghi nhận lần trước
  And chỉ xác nhận nhận máy đã nghiệm thu đạt khi thuộc khoa quản lý và không còn việc khắc phục mở
  And các thay đổi cùng thành công hoặc cùng rollback

Scenario: TC-22 Kết quả không hợp lệ
  Given chi phí âm hoặc thời gian kết thúc trước bắt đầu hoặc trạng thái đã bị thay đổi
  When hoàn tất sửa chữa
  Then hệ thống từ chối với lỗi dữ liệu hoặc xung đột tương ứng
  And không đóng yêu cầu hoặc cập nhật trạng thái thiết bị một phần
```

## US-12 Xem lịch sử sửa chữa

Là người có quyền xem thiết bị, tôi muốn xem các yêu cầu/phiếu sửa chữa để theo dõi những lần xử lý trước. FR-11; UC-12; Sprint 3; Must.

```gherkin
Scenario: TC-23 Lịch sử đúng hồ sơ
  Given thiết bị có yêu cầu và phiếu sửa chữa liên kết hợp lệ
  When người có quyền xem lịch sử
  Then hiển thị các lần xử lý đúng thiết bị theo thứ tự xác định
  And thông tin chi phí, nội dung, thời gian khớp dữ liệu đã lưu

Scenario: TC-24 Lịch sử vượt quyền
  Given người dùng không có quyền xem thiết bị
  When gọi trực tiếp API lịch sử của thiết bị đó
  Then backend từ chối và không trả dữ liệu sửa chữa
```

## Nhóm Epic và phần bổ sung

EP-01–EP-05 và EP-07 được đưa vào phạm vi đích theo quyết định 18/10, có các Story dự thảo bên dưới; lịch triển khai còn cần xác định. EP-06 chỉ áp dụng chức năng thực sự được chọn, không tự thêm mọi tiện ích. Các Story chứa nhiều thao tác cần tiếp tục tách nếu vượt một Sprint; chưa tuyên bố hoàn thành kiểm tra INVEST.

| Epic | Chức năng | Điều kiện trước khi nhận |
|---|---|---|
| EP-01 | Lập kế hoạch và nhật ký bảo trì | Chốt chu kỳ, ngày đến hạn, người thực hiện và kết quả |
| EP-02 | Bảo hành, kiểm định và cảnh báo hạn | Chốt chứng từ, lịch, phạm vi nhắc việc |
| EP-03 | Điều chuyển và duyệt phiếu | Chốt người duyệt, trạng thái và lịch sử khoa |
| EP-04 | Mua sắm, kiểm kê và thanh lý | Chốt quy trình; bổ sung chi tiết từng thiết bị kiểm kê |
| EP-05 | Kho, nhập/xuất và cấp vật tư | Thiết kế giao dịch kho và chống cấp phát vượt tồn |
| EP-06 | QR, import/export, thống kê | Có yêu cầu định dạng, dữ liệu và quyền cụ thể |
| EP-07 | CRUD đầy đủ các danh mục | Tách từng danh mục, chốt xóa/khóa khi đã có tham chiếu |

## US-13 Bảo hành

Là cán bộ quản lý thiết bị, tôi muốn ghi thời hạn và điều khoản bảo hành để tra cứu đúng đơn vị và thời gian được bảo hành. FR-12; UC-13; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-25 Bảo hành hợp lệ
  Given người dùng có quyền và thiết bị/NCC hợp lệ và ngày kết thúc không trước ngày bắt đầu
  When lưu thông tin bảo hành
  Then thông tin bảo hành được đọc lại đúng thiết bị

Scenario: TC-26 Bảo hành bị từ chối
  Given ngày kết thúc trước ngày bắt đầu hoặc người dùng không có quyền
  When lưu thông tin bảo hành
  Then không lưu thông tin bảo hành sai và trả lỗi phù hợp
```

## US-14 Kế hoạch bảo trì

Là kỹ thuật viên, tôi muốn lập kế hoạch và chu kỳ bảo trì để chuẩn bị công việc bảo dưỡng thiết bị. FR-13; UC-14; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-27 Kế hoạch bảo trì hợp lệ
  Given người dùng có quyền và thiết bị hợp lệ, ngày bắt đầu và chu kỳ dương nếu có
  When lưu kế hoạch bảo trì
  Then đọc lại kế hoạch, ngày và chu kỳ đúng theo dữ liệu đã nhập

Scenario: TC-28 Kế hoạch bảo trì bị từ chối
  Given chu kỳ không dương hoặc thiết bị không tồn tại
  When lưu kế hoạch bảo trì
  Then từ chối dữ liệu sai, không tạo kế hoạch mồ côi
```

## US-15 Nhật ký bảo trì

Là kỹ thuật viên, tôi muốn ghi ngày, người thực hiện và kết quả bảo trì để theo dõi việc đã làm so với kế hoạch. FR-14; UC-15; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-29 Nhật ký bảo trì hợp lệ
  Given người dùng có quyền và kế hoạch và người thực hiện tồn tại, kết quả hợp lệ
  When ghi một lần thực hiện bảo trì
  Then nhật ký gắn đúng kế hoạch và đọc lại được kết quả

Scenario: TC-30 Nhật ký bảo trì bị từ chối
  Given kế hoạch không tồn tại hoặc gửi kết quả ngoài tập đã duyệt
  When ghi một lần thực hiện bảo trì
  Then không tạo nhật ký sai tham chiếu hoặc kết quả
```

## US-16 Kiểm định và hiệu chuẩn

Là cán bộ quản lý thiết bị, tôi muốn lưu ngày kiểm định, kỳ tiếp theo và chứng nhận để theo dõi lịch sử an toàn thiết bị. FR-15; UC-16; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-31 Kiểm định và hiệu chuẩn hợp lệ
  Given người dùng có quyền và thiết bị và cặp ngày kiểm định/tiếp theo hợp lệ theo quy tắc đã chốt
  When lưu kết quả kiểm định hoặc hiệu chuẩn
  Then đọc lại ngày, kết quả và chứng nhận đúng hồ sơ

Scenario: TC-32 Kiểm định và hiệu chuẩn bị từ chối
  Given ngày tiếp theo không hợp lệ hoặc tài khoản không có quyền
  When lưu kết quả kiểm định hoặc hiệu chuẩn
  Then từ chối và không sửa hồ sơ kiểm định trái quyền
```

## US-17 Điều chuyển thiết bị

Là cán bộ quản lý thiết bị, tôi muốn lập phiếu và xử lý điều chuyển theo quyền để giữ khoa quản lý và lịch sử điều chuyển nhất quán. FR-16; UC-17; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-33 Điều chuyển thiết bị hợp lệ
  Given người dùng có quyền và khoa nguồn/đích khác nhau, thiết bị ở khoa nguồn và người thao tác có quyền của bước tương ứng
  And đã đến ngày điều chuyển theo giờ Việt Nam
  When lập phiếu hoặc duyệt phiếu theo trạng thái hợp lệ
  Then phiếu đã duyệt chờ khoa đích nhận, khoa quản lý hiện tại giữ quyền trong thời gian chờ
  And khi nhân viên thuộc khoa đích xác nhận nhận máy, đổi khoa, kết thúc phân công cũ và ghi lịch sử trong cùng giao dịch
  And khi khoa đích từ chối, lưu lý do và giữ khoa gốc

Scenario: TC-34 Điều chuyển thiết bị bị từ chối
  Given phiếu đã xử lý, khoa hiện tại khác nguồn dự kiến hoặc chưa đến ngày điều chuyển theo giờ Việt Nam
  When gửi thao tác lập hoặc duyệt phiếu tương ứng
  Then báo xung đột và không đổi khoa hoặc lịch sử một phần
```

## US-18 Dự án và gói thầu

Là cán bộ quản lý thiết bị, tôi muốn quản lý thông tin dự án và gắn thiết bị để truy vết nguồn mua sắm của tài sản. FR-17; UC-18; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-35 Dự án và gói thầu hợp lệ
  Given người dùng có quyền và mã dự án duy nhất, ngày hợp lệ và thiết bị tồn tại nếu được gắn
  When lưu dự án và liên kết thiết bị
  Then thông tin dự án và quan hệ thiết bị đọc lại được

Scenario: TC-36 Dự án và gói thầu bị từ chối
  Given mã dự án trùng hoặc ngày kết thúc trước bắt đầu
  When lưu dự án và liên kết thiết bị
  Then từ chối dữ liệu sai, không ghi đè dự án khác
```

## US-19 Đề xuất mua sắm

Là nhân viên khoa có quyền, tôi muốn lập và theo dõi phiếu mua sắm để ghi nhận nhu cầu trang bị của khoa. FR-18; UC-19; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-37 Đề xuất mua sắm hợp lệ
  Given người dùng có quyền và người đề xuất thuộc phạm vi khoa, tiêu đề và dự toán hợp lệ
  When lập phiếu và xử lý phê duyệt bằng vai trò có quyền tương ứng
  Then lưu trạng thái và nội dung theo luồng duyệt đã chốt

Scenario: TC-38 Đề xuất mua sắm bị từ chối
  Given dự toán âm hoặc người đề xuất cố tự duyệt khi không có quyền
  When lập phiếu và xử lý phê duyệt bằng vai trò có quyền tương ứng
  Then không đổi phiếu ngoài quyền và trả lỗi phù hợp
```

## US-20 Kiểm kê từng thiết bị

Là cán bộ kiểm kê có quyền, tôi muốn ghi kết quả từng thiết bị trong một đợt kiểm kê để đối chiếu thực tế với hồ sơ. FR-19; UC-20; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-39 Kiểm kê từng thiết bị hợp lệ
  Given người dùng có quyền và đợt đang thực hiện, thiết bị hợp lệ và chưa có dòng chi tiết tương ứng
  When ghi kết quả kiểm kê của thiết bị
  Then kết quả gắn đúng đợt/thiết bị, tổng hợp được từ chi tiết

Scenario: TC-40 Kiểm kê từng thiết bị bị từ chối
  Given trùng thiết bị trong đợt hoặc đợt đã đóng
  When ghi kết quả kiểm kê của thiết bị
  Then từ chối trùng hoặc cập nhật sai trạng thái, giữ chi tiết nhất quán
```

## US-21 Thanh lý thiết bị

Là cán bộ quản lý tài sản có quyền, tôi muốn lập và kết thúc hồ sơ thanh lý để theo dõi tài sản kết thúc sử dụng và giá trị thu hồi. FR-20; UC-21; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-41 Thanh lý thiết bị hợp lệ
  Given người dùng có quyền và thiết bị đủ điều kiện, ngày và giá trị thu hồi hợp lệ
  When xử lý hồ sơ thanh lý theo quyền và bước được duyệt
  Then hồ sơ và trạng thái thiết bị nhất quán; lịch sử cũ còn được bảo toàn

Scenario: TC-42 Thanh lý thiết bị bị từ chối
  Given giá trị thu hồi âm hoặc thanh lý lặp một hồ sơ đã hoàn tất
  When xử lý hồ sơ thanh lý theo quyền và bước được duyệt
  Then từ chối và không thay đổi tài sản hay lịch sử một phần
```

## US-22 Danh mục vật tư

Là nhân viên kho có quyền, tôi muốn quản lý mã vật tư và đơn vị tính để nhận diện thống nhất vật tư hoặc phụ tùng. FR-21; UC-22; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-43 Danh mục vật tư hợp lệ
  Given người dùng có quyền và mã vật tư chưa trùng và đơn vị tính hợp lệ
  When tạo hoặc cập nhật danh mục vật tư
  Then mã, tên và đơn vị được lưu và dùng khi nhập/cấp phát

Scenario: TC-44 Danh mục vật tư bị từ chối
  Given mã trùng hoặc đơn vị không tồn tại
  When tạo hoặc cập nhật danh mục vật tư
  Then không tạo vật tư trùng hoặc tham chiếu mồ côi
```

## US-23 Nhập và theo dõi tồn kho

Với vật tư theo lô, thủ kho ghi số lô và hạn dùng, xem số dư từng lô và lượng còn có thể cấp. Khi gửi lại cùng mã giao dịch nhưng đổi số lô hoặc hạn dùng, hệ thống báo xung đột.

Là nhân viên kho có quyền, tôi muốn ghi nhận nguồn tăng tồn và mức tối thiểu để đối chiếu tồn kho và phát hiện thiếu vật tư. FR-22; UC-23; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-45 Nhập và theo dõi tồn kho hợp lệ
  Given người dùng có quyền và vật tư hợp lệ, số lượng nhập dương và mô hình kho đã được chốt
  When ghi một giao dịch nhập và tra tồn so với ngưỡng tối thiểu
  Then tồn tăng đúng cùng lịch sử giao dịch, hiển thị dấu hiệu dưới ngưỡng nếu có

Scenario: TC-46 Nhập và theo dõi tồn kho bị từ chối
  Given số lượng nhập không dương hoặc xử lý lặp cùng giao dịch
  When ghi một giao dịch nhập và tra tồn so với ngưỡng tối thiểu
  Then từ chối hoặc chống lặp theo hợp đồng, không tăng tồn hai lần
```

## US-24 Cấp phát vật tư theo khoa

Khi thủ kho cấp vật tư theo lô, hệ thống phân bổ từ lô còn hạn gần nhất. Nếu số lượng còn hạn không đủ, toàn bộ phiếu bị từ chối. Người có quyền đọc kho tra cứu được số lượng từ mỗi lô theo chứng từ và nơi nhận.

Là nhân viên kho có quyền, tôi muốn cấp vật tư theo khoa để đối chiếu số lượng và nơi nhận với từng lô. FR-23, UC-24.

```gherkin
Scenario: TC-47 Cấp phát vật tư theo khoa hợp lệ
  Given người dùng có quyền và khoa nhận hợp lệ, số lượng dương và tồn đủ
  When cấp phát vật tư trong một giao dịch
  Then lưu phiếu, giảm tồn đúng và tra được khoa nhận theo lô

Scenario: TC-48 Cấp phát vật tư theo khoa bị từ chối
  Given thiếu khoa nhận, có thiết bị nhận, thiếu quyền hoặc tổng lượng cấp vượt tồn
  When cấp phát vật tư trong một giao dịch
  Then từ chối phiếu và giữ nguyên số dư, lô và sổ kho
```

## US-25 Nhà cung cấp và lĩnh vực

Là cán bộ quản lý thiết bị, tôi muốn quản lý thông tin nhà cung cấp và nhóm thiết bị phục vụ để chọn đối tác phù hợp với thiết bị. FR-24; UC-25; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-49 Nhà cung cấp và lĩnh vực hợp lệ
  Given người dùng có quyền và mã NCC duy nhất và nhóm thiết bị được chọn tồn tại
  When lưu NCC và liên kết lĩnh vực
  Then thông tin NCC và danh sách nhóm thiết bị đọc lại nhất quán

Scenario: TC-50 Nhà cung cấp và lĩnh vực bị từ chối
  Given mã NCC trùng hoặc nhóm thiết bị không tồn tại
  When lưu NCC và liên kết lĩnh vực
  Then từ chối dữ liệu sai, không tạo liên kết trùng/mồ côi
```

## US-26 Quản lý danh mục thiết bị

Là cán bộ quản lý thiết bị, tôi muốn tạo và chỉnh nhóm, chủng loại và đơn vị để bổ sung dữ liệu cho hồ sơ mà không phải sửa seed. FR-25; UC-26; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-51 Quản lý danh mục thiết bị hợp lệ
  Given người dùng có quyền và mã/tên theo ràng buộc duy nhất và quan hệ nhóm hợp lệ
  When tạo hoặc cập nhật danh mục theo loại được phép
  Then danh mục đọc lại được và được dùng khi nhập thiết bị

Scenario: TC-52 Quản lý danh mục thiết bị bị từ chối
  Given xóa danh mục đang được thiết bị tham chiếu hoặc nhập mã trùng
  When tạo hoặc cập nhật danh mục theo loại được phép
  Then không phá tham chiếu và báo lỗi hoặc khóa theo chính sách đã chốt
```

## US-27 Thiết bị đăng nhập và phiên

Là người dùng đã đăng nhập, tôi muốn xem và thu hồi phiên thuộc tài khoản để kiểm soát thiết bị còn được truy cập. FR-26; UC-27; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-53 Thiết bị đăng nhập và phiên hợp lệ
  Given người dùng có quyền và người dùng có thiết bị/phiên thuộc tài khoản của mình
  When xem danh sách và thu hồi một phiên theo hợp đồng xác thực
  Then phiên được đánh dấu thu hồi, không được cấp refresh mới; access token theo hiệu lực đã chốt

Scenario: TC-54 Thiết bị đăng nhập và phiên bị từ chối
  Given cố xem hoặc thu hồi phiên của người khác khi không có quyền
  When xem danh sách và thu hồi một phiên theo hợp đồng xác thực
  Then từ chối và không thay đổi phiên ngoài phạm vi
```

## US-28 Quản lý vai trò và quyền

Là quản trị viên, tôi muốn quản lý danh mục vai trò, quyền và liên kết để phân quyền nhất quán cho các phân hệ. FR-27; UC-28; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-55 Quản lý vai trò và quyền hợp lệ
  Given người dùng có quyền và người thao tác có quyền quản trị và mã vai trò/quyền hợp lệ
  When cập nhật vai trò và quyền được gán
  Then lưu liên kết và thực thi hiệu lực quyền theo chính sách phiên đã chốt

Scenario: TC-56 Quản lý vai trò và quyền bị từ chối
  Given người không có quyền tự gán quyền quản trị hoặc gửi mã không tồn tại
  When cập nhật vai trò và quyền được gán
  Then không nâng quyền trái phép và không lưu liên kết mồ côi
```

## US-29 Cơ cấu khoa và thời kỳ nhân sự

Là cán bộ quản lý tổ chức có quyền, tôi muốn quản lý khoa cấp trên, trưởng khoa và thời kỳ công tác để theo dõi cơ cấu và phân công theo thời gian. FR-28; UC-29; thuộc phạm vi đích, đợt sau demo đầu; chưa có lịch cam kết. Nghiệp vụ/quyền và schema bổ sung là đề xuất cần Q-05/Q-10/Q-16, cùng Q-09 cho phiên xác thực.

```gherkin
Scenario: TC-57 Cơ cấu khoa và thời kỳ nhân sự hợp lệ
  Given người dùng có quyền và đơn vị/người hợp lệ, cơ cấu không chu kỳ và khoảng ngày hợp lệ
  When lưu cơ cấu và một thời kỳ phân công nhân sự
  Then quan hệ được lưu, truy vấn được thời kỳ đúng theo quyền đã chốt

Scenario: TC-58 Cơ cấu khoa và thời kỳ nhân sự bị từ chối
  Given khoa tự làm tổ tiên của mình hoặc ngày kết thúc trước bắt đầu
  When lưu cơ cấu và một thời kỳ phân công nhân sự
  Then từ chối chu kỳ/ngày sai và giữ dữ liệu tổ chức nhất quán
```


## US-GW-01 Điểm vào API và routing/mock

Là người phát triển frontend, tôi muốn điểm vào API ổn định và fixture mock có đánh dấu để phát triển song song. Nguồn COURSE-10/SRC-01 tuần 3; người dùng yêu cầu thực hiện ngày 01/11/2026. AC Given–When–Then TC-GW-01–04 và quy tắc triển khai tại [đặc tả Gateway](13-api-gateway.md). Bằng chứng ở [kiểm chứng Gateway](testing/gateway.md); không đổi các Story/TC trước đó hoặc tự nhận đã nghiệm thu môn học.

Bổ sung US-19 (04/12/2026). Khi người xét duyệt có quyền mở Tổng quan, họ thấy dự toán theo khoa và có thể lọc những phiếu mà khoa chưa có máy cùng loại đang sử dụng. Khi quyết định thành công, phiếu rời danh sách chờ. Người thiếu quyền không xem được tổng hợp. Phiếu cũ thiếu loại máy không được tính vào bộ lọc này.

Bổ sung US-07 theo yêu cầu ngày 04/12/2026. Với tài khoản có quyền đọc thiết bị, khi chọn một loại máy trên Tổng quan thì mỗi khoa hiển thị số máy tương ứng. Khi bấm vào khoa, người xem thấy phân bố trạng thái của từng loại, kể cả loại khác với bộ lọc so sánh. Khoa chưa có thiết bị chưa thanh lý hiển thị 0 máy. Người có phạm vi một khoa chỉ nhận số liệu của khoa được phân công.

US-07 bổ sung phần hiển thị theo vai trò. Khi đăng nhập bằng tài khoản quản lý, người dùng thấy biểu đồ nhiều khoa và đề xuất trong phạm vi quyền. Với kỹ thuật viên, trang chủ hiển thị yêu cầu sửa chữa và số phiếu chờ. Với nhân viên khoa, trang chủ hiển thị chi tiết khoa được phân công; khi chưa có phân công thì hiện trạng thái trống.

## Tiêu chí bổ sung đợt 1

- US-07/16/17/19. Với máy duy nhất của khoa, khi kiểm định không đạt thì quản lý thấy một máy tạm ngừng, không máy đang sử dụng và phiếu mua thuộc bộ lọc thiếu máy. Người có quyền nhận cũng bị chặn cho đến khi hoàn tất khắc phục. Khoa ngoài phạm vi không hiện.
- US-11/12. Với phiếu đang sửa, khi kỹ thuật viên hẹn chờ linh kiện thì phiếu giữ lịch sử và tiếp tục được ở ca sau. Nhân viên khoa không được tiếp tục sửa. Kết luận không thể sửa không tự thanh lý.
- US-13–16. Với 100 mốc cũ và lịch kiểm định ngày mai, người có quyền vẫn tìm thấy lịch qua phân trang và bộ lọc. Không trả thiết bị ngoài khoa được xem.

## Tiêu chí bổ sung đợt 2

| Story và giá trị | Khi đã có | Khi thao tác | Kết quả và ngoại lệ |
|---|---|---|---|
| US-06 · Khoa nhận máy đã nghiệm thu | Máy mới chưa sử dụng | Người quản lý khác người tạo nghiệm thu, khoa nhận | Máy được sử dụng sau khi nhận. Chặn tự nghiệm thu, sai khoa hoặc thiếu kiểm định bắt buộc. |
| US-17/19/21 · Quản lý kiểm soát phê duyệt | Phiếu chờ quyết định | Người lập tự duyệt hoặc từ chối | Chặn cả ADMIN. Người khác đủ quyền vẫn có thể xử lý. |
| US-07/11 · Theo dõi nhật ký và chi phí sửa chữa | Có giờ dự kiến, giờ thực tế hoặc kết quả sửa | Quản lý chọn kỳ, khoa | Biểu đồ hiển thị số lần sửa và tổng chi phí. Xem giờ máy trong chi tiết thiết bị. Chặn ghi trùng ngày, sai phạm vi hoặc thiếu quyền xem. |
| US-23/24 · Kho ngăn cấp nhầm lô thu hồi | Lô đã cấp một phần | Người có quyền quản lý kho thu hồi và đối chiếu | Loại lô khỏi cấp phát, giữ lịch sử. Chặn ghi vượt số đã cấp và đối chiếu lặp. |
| US-20 · Quản lý giải trình sai lệch | Đợt đã đóng và có chênh lệch | Quản lý lưu kết luận kèm biên bản | Giữ nguyên kiểm kê và hồ sơ. Chặn kết luận lặp hoặc dòng khớp. |

## Tiêu chí V11

- US-19/21. Khi có phiếu chờ thẩm định, nếu quản lý khác người lập gửi nhận xét đạt thì Ban giám đốc mới được quyết định. Từ chối cần lý do. Không ghi nhận quyết định khi sai người, sai bước hoặc phiên bản cũ.
- US-27/28. Khi quản trị đăng nhập, hệ thống chỉ hiện quản lý tài khoản, vai trò, nhật ký và hồ sơ cá nhân. Khi quản trị yêu cầu xử lý phiếu tài sản, API từ chối.
