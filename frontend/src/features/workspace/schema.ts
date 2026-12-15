export type Row = Record<string, any>;
export type Field = { key: string; label: string; type?: 'text'|'textarea'|'number'|'money'|'date'|'email'|'password'|'select'|'equipment'|'people'|'boolean'; required?: boolean; source?: string; options?: [string,string][]; multiple?: boolean; nameValue?: boolean; max?: number; min?: number };
export type Column = [string,string];
export type Resource = { key: string; label: string; path: string; columns: Column[]; fields?: Field[]; permission?: string; createPath?: string; editable?: boolean; array?: boolean; search?: boolean; equipmentFilter?: boolean };
const t=(key:string,label:string,required=false,max=255):Field=>({key,label,required,max});
const d=(key:string,label:string,required=true):Field=>({key,label,type:'date',required});
const sel=(key:string,label:string,source:string,required=false):Field=>({key,label,type:'select',source,required});
const money=(key:string,label:string):Field=>({key,label,type:'money',required:true});
const eq:Field={key:'equipmentId',label:'Thiết bị',type:'equipment',required:true};
const result:Field={key:'result',label:'Kết quả',type:'select',required:true,options:[['DAT','Đạt'],['KHONG_DAT','Không đạt']]};
export const equipmentStates:[string,string][]=[['TAM_NGUNG','Tạm ngừng sử dụng'],['CHUA_SU_DUNG','Chưa sử dụng'],['DANG_SU_DUNG','Đang sử dụng'],['HONG','Hỏng'],['BAO_TRI','Bảo trì'],['DA_THANH_LY','Đã thanh lý']];
export const care:Resource[]=[
 {key:'corrective-actions',label:'Thiết bị cần khắc phục',path:'/care/corrective-actions',equipmentFilter:true,columns:[['equipmentCode','Thiết bị'],['departmentName','Khoa'],['kind','Nguồn'],['reason','Lý do'],['assigneeName','Người phụ trách'],['dueDate','Hạn xử lý'],['status','Trạng thái']]},
 {key:'due',label:'Lịch cần theo dõi',path:'/care/due',columns:[['kind','Nghiệp vụ'],['equipmentCode','Mã thiết bị'],['title','Thiết bị'],['dueDate','Đến hạn'],['timing','Tình trạng']]},
 {key:'warranties',label:'Bảo hành',path:'/care/warranties',equipmentFilter:true,permission:'CARE_WRITE',editable:true,columns:[['equipmentCode','Thiết bị'],['startDate','Bắt đầu'],['endDate','Kết thúc'],['warrantyTerms','Điều khoản']],fields:[eq,sel('providerId','Nhà cung cấp','providers'),d('startDate','Bắt đầu bảo hành'),d('endDate','Kết thúc bảo hành'),t('warrantyTerms','Điều khoản')]},
 {key:'maintenances',label:'Kế hoạch bảo trì',path:'/care/maintenances',equipmentFilter:true,permission:'CARE_WRITE',editable:true,columns:[['equipmentCode','Thiết bị'],['title','Công việc'],['startDate','Bắt đầu'],['frequencyMonths','Chu kỳ (tháng)']],fields:[eq,t('title','Công việc bảo trì',true),sel('providerId','Đơn vị bảo trì','providers'),d('startDate','Ngày bắt đầu'),{key:'frequencyMonths',label:'Chu kỳ (tháng, để trống nếu một lần)',type:'number',min:1,max:120}]},
 {key:'maintenance-logs',label:'Nhật ký bảo trì',path:'/care/maintenance-logs',equipmentFilter:true,columns:[['equipmentCode','Thiết bị'],['title','Công việc'],['performedDate','Thực hiện'],['resultStatus','Kết quả'],['notes','Ghi nhận']]},
 {key:'inspections',label:'Kiểm định',path:'/care/inspections',equipmentFilter:true,permission:'CARE_WRITE',columns:[['equipmentCode','Thiết bị'],['inspectionDate','Ngày kiểm định'],['nextInspectionDate','Kỳ tiếp theo'],['certificateNumber','Chứng nhận'],['result','Kết quả']],fields:[eq,d('inspectionDate','Ngày kiểm định'),d('nextInspectionDate','Kỳ kiểm định tiếp theo'),t('inspectionBody','Đơn vị kiểm định',true),t('certificateNumber','Số chứng nhận',true,100),result]},
];
export const assets:Resource[]=[
 {key:'procurements',label:'Mua sắm',path:'/assets/procurements',permission:'PROCUREMENT_REQUEST',columns:[['title','Nhu cầu'],['departmentName','Khoa đề xuất'],['estimatedCost','Dự toán'],['requestDate','Ngày lập'],['status','Trạng thái']],fields:[sel('departmentId','Khoa đề xuất','departments',true),t('title','Nhu cầu mua sắm',true),sel('deviceId','Loại thiết bị đề nghị','deviceTypes'),{key:'requestedQuantity',label:'Số lượng (khi chọn loại thiết bị)',type:'number',min:1,max:1000000000},money('estimatedCost','Kinh phí dự kiến (VNĐ)')]},
 {key:'transfers',label:'Điều chuyển',path:'/assets/transfers',permission:'ASSET_MANAGE',columns:[['equipmentCode','Thiết bị'],['fromDepartmentId','Khoa giao'],['toDepartmentId','Khoa nhận'],['transferDate','Ngày chuyển'],['status','Trạng thái']],fields:[eq,sel('toDepartmentId','Khoa nhận','departments',true),d('transferDate','Ngày điều chuyển'),t('reason','Lý do điều chuyển',true)]},
 {key:'inventories',label:'Kiểm kê',path:'/assets/inventories',permission:'ASSET_MANAGE',columns:[['title','Đợt kiểm kê'],['departmentId','Phạm vi khoa'],['startDate','Bắt đầu'],['endDate','Kết thúc'],['unresolved','Chênh lệch chưa xử lý'],['status','Trạng thái']],fields:[t('title','Tên đợt kiểm kê',true),sel('departmentId','Khoa (bỏ trống để kiểm kê toàn bộ)','departments'),d('startDate','Ngày bắt đầu')]},
 {key:'liquidations',label:'Thanh lý',path:'/assets/liquidations',permission:'ASSET_MANAGE',columns:[['equipmentCode','Thiết bị'],['liquidationDate','Ngày thanh lý'],['reason','Lý do'],['recoveredAmount','Thu hồi'],['status','Trạng thái']],fields:[eq,d('liquidationDate','Ngày thanh lý'),t('reason','Lý do thanh lý',true),money('recoveredAmount','Giá trị thu hồi (VNĐ)')]},
];
const code=t('code','Mã',true,50), name=t('name','Tên',true), description=t('description','Mô tả');
export const supplyCatalog: Resource = {
  key: 'supply-categories',
  label: 'Vật tư / phụ tùng',
  path: '/administration/catalogs/supply-categories',
  fields: [code, name, sel('unitId', 'Đơn vị tính', 'units')],
  columns: [['code', 'Mã'], ['name', 'Vật tư / phụ tùng'], ['unitId', 'Đơn vị']],
  permission: 'CATALOG_MANAGE',
};
export const catalogs:Resource[]=[
 {key:'categories',label:'Nhóm thiết bị',path:'/administration/catalogs/categories',fields:[code,name,description],columns:[['code','Mã'],['name','Nhóm thiết bị'],['description','Mô tả']]},
 {key:'device-types',label:'Chủng loại',path:'/administration/catalogs/device-types',fields:[code,name,sel('categoryId','Nhóm thiết bị','categories',true),description],columns:[['code','Mã'],['name','Chủng loại'],['categoryId','Nhóm']]},
 {key:'units',label:'Đơn vị tính',path:'/administration/catalogs/units',fields:[name,description],columns:[['name','Đơn vị'],['description','Mô tả']]},
 {key:'providers',label:'Nhà cung cấp',path:'/administration/catalogs/providers',fields:[code,name,t('taxCode','Mã số thuế',false,50),t('contactName','Người liên hệ'),t('phone','Điện thoại',false,20),{key:'email',label:'Email',type:'email'},t('address','Địa chỉ'),{key:'isActive',label:'Đang hoạt động',type:'boolean',required:true}],columns:[['code','Mã'],['name','Nhà cung cấp'],['phone','Điện thoại'],['isActive','Hoạt động']]},
 {key:'projects',label:'Dự án / gói thầu',path:'/administration/catalogs/projects',fields:[code,name,t('decisionNumber','Số quyết định'),t('procurementMethod','Hình thức mua sắm'),d('startDate','Ngày bắt đầu',false),d('endDate','Ngày kết thúc',false),{key:'status',label:'Trạng thái',type:'select',options:[['DANG_THUC_HIEN','Đang thực hiện'],['HOAN_THANH','Hoàn thành'],['TAM_DUNG','Tạm dừng']]}],columns:[['code','Mã'],['name','Dự án / gói thầu'],['startDate','Bắt đầu'],['status','Trạng thái']]},
 supplyCatalog,
].map(s=>({...s,permission:'CATALOG_MANAGE',editable:true,search:true} as Resource));
export const stock:Resource[]=[
 {key:'balances',label:'Tồn kho',path:'/stock/balances',columns:[['code','Mã vật tư'],['name','Vật tư'],['quantityInStock','Tồn hiện tại'],['availableQuantity','Có thể cấp'],['minRequiredQuantity','Tồn tối thiểu'],['lowStock','Cần bổ sung']]},
 {key:'lots',label:'Tồn theo lô',path:'/stock/lots',search:true,columns:[['code','Mã vật tư'],['name','Vật tư'],['lotNumber','Số lô'],['expiryDate','Hạn dùng'],['remaining','Còn trong lô'],['expired','Đã hết hạn'],['recallStatus','Thu hồi']]},
 {key:'lot-trace',label:'Truy xuất lô',path:'/stock/lot-trace',search:true,columns:[['lotNumber','Số lô'],['name','Vật tư'],['kind','Giao dịch'],['quantity','Số lượng'],['departmentName','Khoa nhận'],['equipmentCode','Thiết bị nhận'],['reference','Chứng từ'],['occurredAt','Thời gian'],['recalledAt','Thu hồi từ'],['returned','Đã thu về'],['notReturned','Không thu được']]},
 {key:'movements',label:'Sổ giao dịch',path:'/stock/movements',columns:[['name','Vật tư'],['kind','Loại'],['quantity','Số lượng'],['balanceAfter','Tồn sau'],['reference','Chứng từ / lý do'],['occurredAt','Thời gian']]},
 {key:'allocations',label:'Cấp phát',path:'/stock/allocations',columns:[['name','Vật tư'],['allocatedQuantity','Số lượng'],['departmentName','Khoa nhận'],['equipmentCode','Thiết bị nhận'],['allocatedDate','Thời gian']]},
];
export const departments:Resource={key:'departments',label:'Khoa phòng',path:'/departments',array:true,permission:'DEPARTMENT_MANAGE',editable:true,columns:[['code','Mã'],['name','Khoa phòng'],['parentDepartmentId','Khoa cấp trên'],['email','Email'],['phone','Điện thoại']],fields:[code,name,t('address','Địa chỉ'),{key:'email',label:'Email',type:'email'},t('phone','Điện thoại',false,20),sel('parentDepartmentId','Khoa cấp trên','departments'),{key:'managerUserId',label:'Trưởng khoa',type:'people'}]};
export const accounts:Resource={key:'accounts',label:'Tài khoản',path:'/administration/accounts',createPath:'/users',search:true,permission:'USER_MANAGE',columns:[['username','Tên đăng nhập'],['displayName','Họ tên'],['email','Email'],['isActive','Hoạt động'],['roles','Vai trò']],fields:[t('username','Tên đăng nhập',true),t('displayName','Họ tên',true),{key:'email',label:'Email',type:'email',required:true},{key:'password',label:'Mật khẩu khởi tạo',type:'password',required:true,min:12,max:72},{key:'roles',label:'Vai trò',type:'select',source:'roles',multiple:true,nameValue:true,required:true}]};
export const roles:Resource={key:'roles',label:'Vai trò và quyền',path:'/administration/roles',array:true,permission:'USER_MANAGE',editable:true,columns:[['name','Vai trò'],['description','Mô tả'],['permissions','Quyền thao tác']],fields:[t('name','Mã vai trò (CHU_HOA)',true,50),description,{key:'permissionIds',label:'Quyền thao tác',type:'select',source:'permissions',multiple:true,required:true}]};
export const sessions:Resource={key:'sessions',label:'Phiên truy cập',path:'/administration/sessions',array:true,columns:[['deviceName','Thiết bị'],['registeredAt','Đăng nhập'],['isActive','Hoạt động'],['currentSession','Phiên hiện tại']]};
export const labels:Record<string,string>={QUA_HAN:'Quá hạn',HOM_NAY:'Hôm nay',SAP_DEN:'Sắp đến hạn',CHO_DUYET:'Chờ duyệt',DA_DUYET:'Đã duyệt',TU_CHOI:'Từ chối',DA_HUY:'Đã hủy',DANG_KIEM_KE:'Đang kiểm kê',DA_DONG:'Đã đóng',DAT:'Đạt',KHONG_DAT:'Không đạt',RECEIPT:'Nhập kho',ALLOCATION:'Cấp phát',OPENING:'Tồn đầu kỳ',BAO_HANH:'Bảo hành',BAO_TRI:'Bảo trì',KIEM_DINH:'Kiểm định',HOAN_THANH:'Hoàn thành',DANG_THUC_HIEN:'Đang thực hiện',TAM_DUNG:'Tạm dừng',ADMIN:'Quản trị hệ thống',EQUIPMENT_MANAGER:'Quản lý thiết bị',TECHNICIAN:'Kỹ thuật viên',DEPARTMENT_STAFF:'Nhân viên khoa'};
export const executionFields:Field[]=[d('performedDate','Ngày thực hiện'),{...result,key:'resultStatus'}, {key:'notes',label:'Công việc và kết quả',type:'textarea',required:true,max:500}];
const stockQuantityFields:Field[]=[sel('supplyCategoryId','Vật tư','supplyCategories',true),{key:'quantity',label:'Số lượng',type:'number',required:true,min:1,max:1000000000}];
export const receiptFields:Field[]=[...stockQuantityFields,t('lotNumber','Số lô (vật tư quản lý theo lô)',false,80),d('expiryDate','Hạn dùng của lô',false),sel('providerId','Nhà cung cấp','providers'),t('reference','Chứng từ / lý do nhập',true)];
export const allocationFields:Field[]=[...stockQuantityFields,sel('departmentId','Khoa nhận (chọn khoa hoặc thiết bị)','departments'),{...eq,required:false,label:'Thiết bị nhận (bỏ trống nếu đã chọn khoa)'},t('reference','Chứng từ / lý do cấp phát',true)];
Object.assign(labels,Object.fromEntries(equipmentStates),{
 DIRECTOR:'Ban giám đốc',ASSET_DECIDE:'Quyết định mua sắm và thanh lý',CHO_THAM_DINH:'Chờ thẩm định',
 APPRAISED:'Đã thẩm định, trình Ban giám đốc',APPRAISAL_DECLINED:'Không thông qua thẩm định',
 BINH_THUONG:'Không thu hồi',DANG_THU_HOI:'Chờ đối chiếu',DA_CACH_LY:'Đã khóa và đối chiếu',
 DA_DOI_CHIEU:'Đã đối chiếu lại',DA_DIEU_CHUYEN:'Đã điều chuyển',DA_BAO_HONG:'Đã báo hỏng',DA_LAP_BIEN_BAN:'Đã lập biên bản',RESOLVED:'Đã xử lý chênh lệch',
 CHO_XU_LY:'Chờ tiếp nhận',REPAIR_REVIEW:'Nghiệm thu sau sửa chữa',REPAIR_RECEIVE:'Nhận lại thiết bị của khoa',
 CHO_NHAN:'Chờ khoa nhận',DA_NHAN:'Đã nhận máy',TU_CHOI_NHAN:'Từ chối nhận',ASSET_RECEIVE:'Nhận thiết bị điều chuyển về khoa',
 USER_MANAGE:'Quản trị tài khoản',DEPARTMENT_MANAGE:'Quản lý khoa phòng',CATALOG_MANAGE:'Quản lý danh mục',EQUIPMENT_READ:'Đọc hồ sơ thiết bị',EQUIPMENT_WRITE:'Ghi hồ sơ thiết bị',EQUIPMENT_ASSIGN:'Phân công thiết bị',REPAIR_REQUEST:'Báo hỏng',REPAIR_PROCESS:'Xử lý sửa chữa',REPAIR_READ:'Đọc lịch sử sửa chữa',CARE_WRITE:'Ghi bảo hành, bảo trì và kiểm định',ASSET_MANAGE:'Quản lý tài sản và thẩm định',PROCUREMENT_REQUEST:'Đề xuất mua sắm',STOCK_READ:'Xem kho vật tư',STOCK_MANAGE:'Nhập kho và cấp phát'
});
