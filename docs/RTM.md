# Ma trận truy vết yêu cầu dự thảo

Nguồn và phạm vi xem [SRS](SRS_v1.0.md) và [MVP](02-pham-vi-mvp.md). Phạm vi đủ 7 phân hệ do người dùng chọn ngày 18/10; BR/UR/FR chi tiết và quy tắc dưới đây còn là đề xuất. Backend đợt 1 có mã và kết quả kiểm thử theo bảng bằng chứng ngay dưới; các hàng kế hoạch cũ chưa được đồng loạt chuyển thành đạt. Mã UC thể hiện đích đặc tả, không tuyên bố tất cả UC đã được viết.

**Cập nhật triển khai 18/10:** phần ghi “chưa chạy” ở các hàng cũ là trạng thái của kế hoạch trước khi code. FR-01–FR-11 đã có triển khai đầu tiên trong `backend/src/main/java/vn/edu/qltbyt`; xem bảng bằng chứng dưới đây và [test report](testing/backend-dot-1.md). Chưa đánh dấu trọn vẹn mọi Story/TC đạt hoặc các FR-12–FR-28 hoàn thành.

| Nhóm FR | Mã nguồn | Test làm bằng chứng ban đầu |
|---|---|---|
| FR-01, FR-02 | identity/AuthService, AuthController, UserService, UserController; config/SecurityConfig | validatesAuthenticationWithoutExposingCredentials; refreshRotationAndReuseRevokeTheSession; concurrentRefreshSerializesRotationWithoutDeadlock; logoutImmediatelyInvalidatesAccessAndRefresh; adminCanCreateAndLockAccountWithoutLeakingHash |
| FR-03, FR-04 | organization/OrganizationService, OrganizationController; catalog/CatalogController | validatesDepartmentMembershipAssignmentsAndCatalogAccess |
| FR-05, FR-06, FR-07 | equipment/EquipmentService, EquipmentController; identity/AccessScope | createsPersistsAndValidatesEquipment; rejectsStaleEquipmentUpdatesAndDirectDepartmentChange; enforcesDepartmentScopeOnListsDetailsAndHistory; searchesLiteralTextAndPreventsQueryInjection; validatesDepartmentMembershipAssignmentsAndCatalogAccess |
| FR-08–FR-11 | repair/RepairService, RepairController | completesRepairWorkflowWithCorrectActorStateAndHistory; unsuccessfulRepairDoesNotMarkEquipmentAsWorking; acceptsOnlyOnceUnderConcurrentRequests; rollsBackRequestWhenEquipmentUpdateFails; databaseRejectsRepairLinkedToWrongEquipment |
| NFR-01–NFR-03 | API và migration V1/V2 | Test quyền, credential/phiên, FK/check, rollback và cạnh tranh trong report; chưa coi bao phủ mọi tình huống |

Mỗi tên test trên nằm trong `BackendIntegrationTest.java`. NFR-04–NFR-06 chưa có đầy đủ đo tải/khả dụng/chuyển giao. Chưa có kết quả kiểm thử cho các phân hệ sau đợt đầu.

## Yêu cầu chức năng

### Bằng chứng frontend bổ sung

**Đợt đóng gói online 19/10:** bổ sung Dockerfile, Maven `bundle-web`, Spring `cloud` và test `servesOnlyExplicitReadOnlyWebAssetsWithoutOpeningPrivateApi` cho NFR-01/NFR-06, liên quan US-01 và các API bảo vệ. Không thêm FR nghiệp vụ, không thay migration. Bằng chứng build/test và trạng thái chưa deploy ở [kiểm chứng local](testing/deployment-local.md).

Giao diện đợt đầu được truy vết theo [bảng màn hình](10-frontend-demo.md). `frontend/tests/e2e/demo.spec.js` kiểm tra đăng nhập/đổi vai trò, thêm/sửa/tìm thiết bị, báo hỏng, xử lý và lịch sử (FR-01, FR-05/06, FR-08–FR-11; US-01/02, US-06/07, US-09–US-12); ca lỗi bổ sung kiểm tra thông báo đăng nhập sai, kết quả rỗng, lỗi máy chủ và phạm vi khoa. `frontend/tests/client.test.mjs` kiểm tra refresh đồng thời, lỗi refresh, 403, logout khi lỗi mạng và tránh khôi phục phiên đã thoát (NFR-01/02). Xem [kết quả thực tế](testing/frontend-dot-1.md); không suy ra coverage hoặc toàn bộ TC kế hoạch đã đạt. Backend/schema/OpenAPI không đổi trong lượt frontend.

| BR | UR | FR | Story | Use Case | Module đề xuất | Bảng liên quan | Ca thử dự kiến | Trạng thái |
|---|---|---|---|---|---|---|---|---|
| BR-03 | UR-01, UR-02, UR-03, UR-04 | FR-01 | US-01 | UC-01 | identity | users; user_devices/auth_refresh_tokens nếu JWT | TC-01, TC-02 | Dự thảo; chưa chạy |
| BR-03 | UR-01, UR-02, UR-03, UR-04 | FR-01 | US-02 | UC-02 | identity | auth_refresh_tokens/user_devices nếu JWT | TC-03, TC-04 | Dự thảo; chưa chạy |
| BR-03 | UR-01 | FR-02 | US-03 | UC-03 | identity | users, roles, permissions, user_roles, role_permissions | TC-05, TC-06 | Dự thảo; chưa chạy |
| BR-01, BR-03 | UR-01, UR-02 | FR-03 | US-04 | UC-04 | organization | departments, department_users, users | TC-07, TC-08 | Dự thảo; chưa chạy |
| BR-01 | UR-01, UR-02 | FR-04 | US-05 | UC-05 | catalog | equipment_categories, devices, units, providers | TC-09, TC-10 | Dự thảo; chưa chạy |
| BR-01 | UR-02 | FR-05 | US-06 | UC-06 | equipment | equipments, departments, devices, units, providers; projects FK cần xử lý | TC-11, TC-12 | UC mẫu đã có; chưa chạy |
| BR-01, BR-03 | UR-02, UR-03, UR-04 | FR-06 | US-07 | UC-07 | equipment | equipments, departments, department_users | TC-13, TC-14 | Dự thảo; chưa chạy |
| BR-01 | UR-02 | FR-07 | US-08 | UC-08 | equipment | equipment_users, users, equipments | TC-15, TC-16 | Dự thảo; chưa chạy |
| BR-02, BR-03 | UR-03 | FR-08 | US-09 | UC-09 | repair | repair_requests, users, equipments, department_users | TC-17, TC-18 | UC mẫu đã có; chưa chạy |
| BR-02 | UR-04 | FR-09 | US-10 | UC-10 | repair | repair_requests, repairs, equipments | TC-19, TC-20 | Dự thảo; chưa chạy |
| BR-02 | UR-04 | FR-10 | US-11 | UC-11 | repair | repairs, repair_requests, equipments; kết quả/người xử lý cần bổ sung | TC-21, TC-22 | UC mẫu đã có; chưa chạy |
| BR-01, BR-02, BR-03 | UR-02, UR-03, UR-04 | FR-11 | US-12 | UC-12 | repair | repair_requests, repairs, equipments, department_users | TC-23, TC-24 | Dự thảo; chưa chạy |

## Các đợt tiếp theo thuộc phạm vi đầy đủ

| BR | UR | FR | Story | Use Case | Module đề xuất | Bảng liên quan | Ca thử dự kiến | Trạng thái |
|---|---|---|---|---|---|---|---|---|
| BR-04 | UR-02 | FR-12 | US-13 | UC-13 | maintenance | warranties, equipments, providers | TC-25, TC-26 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-04 | UR-04 | FR-13 | US-14 | UC-14 | maintenance | maintenances, equipments, providers | TC-27, TC-28 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-04 | UR-04 | FR-14 | US-15 | UC-15 | maintenance | maintenance_logs, maintenances, users | TC-29, TC-30 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-04 | UR-02 | FR-15 | US-16 | UC-16 | maintenance | equipment_inspections, equipments | TC-31, TC-32 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-05 | UR-02 | FR-16 | US-17 | UC-17 | equipment | equipment_transfers, equipments, departments; trường duyệt cần bổ sung | TC-33, TC-34 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-05 | UR-02 | FR-17 | US-18 | UC-18 | asset | projects, equipments | TC-35, TC-36 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-05 | UR-03 | FR-18 | US-19 | UC-19 | asset | procurement_requests, departments, users; thông tin duyệt cần chốt | TC-37, TC-38 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-05 | UR-02 | FR-19 | US-20 | UC-20 | asset | inventories, equipments; cần bổ sung chi tiết kiểm kê D-09 | TC-39, TC-40 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-05 | UR-02 | FR-20 | US-21 | UC-21 | asset | liquidations, equipments; duyệt và trạng thái đích cần chốt | TC-41, TC-42 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-06 | UR-05 | FR-21 | US-22 | UC-22 | supply | supply_categories, units | TC-43, TC-44 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-06 | UR-05 | FR-22 | US-23 | UC-23 | supply | supplies_inventory, supply_categories; cần mô hình nhập/ledger D-10 | TC-45, TC-46 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-06 | UR-05 | FR-23 | US-24 | UC-24 | supply | supply_allocations, supplies_inventory, supply_categories, departments, equipments | TC-47, TC-48 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-01 | UR-02 | FR-24 | US-25 | UC-25 | catalog | providers, provider_categories, equipment_categories | TC-49, TC-50 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-01 | UR-02 | FR-25 | US-26 | UC-26 | catalog | equipment_categories, devices, units | TC-51, TC-52 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-03 | UR-01, UR-02, UR-03, UR-04, UR-05 | FR-26 | US-27 | UC-27 | identity | user_devices, auth_refresh_tokens, users | TC-53, TC-54 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-03 | UR-01 | FR-27 | US-28 | UC-28 | identity | roles, permissions, role_permissions, user_roles | TC-55, TC-56 | Phạm vi đích; thiết kế dự thảo; chưa chạy |
| BR-01, BR-03 | UR-01, UR-02 | FR-28 | US-29 | UC-29 | organization | departments, department_users, users; khóa thời kỳ cần rà D-06 | TC-57, TC-58 | Phạm vi đích; thiết kế dự thảo; chưa chạy |

## Yêu cầu phi chức năng

| BR | NFR | Story/Use Case liên quan | Thiết kế liên quan | Ca thử dự kiến | Trạng thái |
|---|---|---|---|---|---|
| BR-03 | NFR-01 | US-03/UC-03; US-07/UC-07; US-09/UC-09; US-12/UC-12; mọi route bảo vệ | identity + phạm vi khoa tại backend | TC-NFR-01; TC-06/14/18/24 | Quyền cần chốt; chưa chạy |
| BR-03 | NFR-02 | US-01–US-03/UC-01–UC-03 | identity; password/hash/response/log | TC-NFR-02 | Auth cần chốt; chưa chạy |
| BR-01, BR-02 | NFR-03 | US-06/UC-06; US-10/UC-10; US-11/UC-11 | equipment/repair; giao dịch và FK/check | TC-NFR-03; TC-12/20/22 | Quy tắc cần chốt; chưa chạy |
| BR-01 | NFR-04 | US-07/UC-07 | API danh sách/index/phân trang | TC-NFR-04 | Ngưỡng/tải TBD; chưa chạy |
| BR-01, BR-02 | NFR-05 | US-06–US-12/UC-06–UC-12 | Giao diện, tải/rỗng/lỗi và thao tác bàn phím | TC-NFR-05 | Mục tiêu TBD; chưa chạy |
| BR-01, BR-02, BR-03 | NFR-06 | Toàn bộ sản phẩm đích; T04-02 và T05-06 | Tài liệu/migration/seed/cấu hình | TC-NFR-06 | Chưa có ứng dụng/hướng dẫn chạy |

Ca thử NFR được mô tả trong [kế hoạch kiểm thử](07-ke-hoach-kiem-thu-va-rui-ro.md). NFR xuyên suốt hoặc chuyển giao không cần ép thành chức năng người dùng riêng.

## Cách cập nhật và đo độ phủ

1. Khi chốt yêu cầu, ghi người duyệt và ngày trong sổ quyết định; thêm mã nếu mở rộng phạm vi.
2. Hoàn thiện bảng UC cho mọi mã và đường dẫn đến schema/API/UI có liên quan.
3. Khi triển khai, bổ sung đường dẫn mã nguồn, file test và phiên bản được kiểm tra.
4. Khi chạy test, ghi môi trường, ngày, kết quả, lỗi và bằng chứng; chỉ ghi đạt khi có kết quả.
5. Độ phủ truy vết thiết kế = số yêu cầu nghiệp vụ đã chọn có đường đến FR/US/UC/schema/test dự kiến ÷ tổng số yêu cầu nghiệp vụ đã chọn. Đây khác độ phủ kiểm thử và coverage mã nguồn.

Không dùng sự hiện diện của một hàng trong RTM để kết luận đáp ứng mục tiêu 100% của môn học. Cần kiểm tra chất lượng/tính đầy đủ của các tài liệu được liên kết và trạng thái thực hiện. Các phân hệ ở đợt sau vẫn thuộc phạm vi đầy đủ, không được cắt khỏi sản phẩm cuối hoặc ghi như đã nghiệm thu. NFR-01/02/03 áp dụng các route/dữ liệu mới tương ứng; NFR-06 áp dụng toàn bộ sản phẩm, không chỉ đợt demo.
