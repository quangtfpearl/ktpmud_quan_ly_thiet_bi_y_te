import {test,expect} from '@playwright/test';
import {readFileSync} from 'node:fs';
const password=readFileSync(new URL('../../../.env.local',import.meta.url),'utf8').split(/\r?\n/).find(l=>l.startsWith('APP_DEMO_PASSWORD='))?.split('=').slice(1).join('=');
const stamp=()=>`UI-E2E-${Date.now()}-${Math.floor(Math.random()*10000)}`;
const day=()=>{const d=new Date();return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;};
test.use({actionTimeout:15000});
test.beforeEach(async({baseURL})=>{expect(['127.0.0.1','localhost']).toContain(new URL(baseURL).hostname);});
async function login(page,name='admin'){
 await page.goto('/');await page.getByLabel('Tên đăng nhập',{exact:true}).fill(name);await page.getByLabel('Mật khẩu',{exact:true}).fill(password);await page.getByRole('button',{name:'Đăng nhập',exact:true}).click();await expect(page.getByRole('heading',{name:'Tổng quan vận hành'})).toBeVisible();
}
async function save(page){const d=page.getByRole('dialog').last();await d.getByRole('button',{name:'Xác nhận',exact:true}).click();}
async function setup(request){
 const r=await request.post('/api/v1/auth/login',{data:{username:'admin',password,deviceName:'Workspace E2E setup'}});expect(r.status()).toBe(200);const auth=await r.json();const headers={Authorization:`Bearer ${auth.accessToken}`};
 const deps=await(await request.get('/api/v1/departments',{headers})).json();const catalogs=await(await request.get('/api/v1/catalogs',{headers})).json();
 const depCode=stamp();const dep=await(await request.post('/api/v1/departments',{headers,data:{code:depCode,name:`Khoa ${depCode}`}})).json();expect(dep.id).toBeTruthy();
 const code=stamp();const eq=await(await request.post('/api/v1/equipments',{headers,data:{code,title:`Thiết bị ${code}`,departmentId:dep.id,deviceId:catalogs.deviceTypes[0].id}})).json();expect(eq.id).toBeTruthy();
 await request.post('/api/v1/auth/logout',{headers});return {dep,eq,deps};
}
test('catalog, stock receipt/allocation, technical records and inventory execute through the UI',async({page,request})=>{
 test.setTimeout(180000);const {dep,eq}=await setup(request),errors=[];page.on('pageerror',e=>errors.push(e.message));await login(page);
 await expect(page.getByText('Môi trường đồ án',{exact:true})).toHaveCount(0);
 const catalogRoute='**/api/v1/catalogs';
 const emptySupplyCatalog=async route=>{
  const response=await route.fetch();
  const data=await response.json();
  await route.fulfill({response,json:{...data,supplyCategories:[]}});
 };
 await page.route(catalogRoute,emptySupplyCatalog);
 await page.getByRole('link',{name:'Kho vật tư',exact:true}).click();
 await expect(page.getByRole('button',{name:'Thêm vật tư',exact:true})).toBeVisible();
 await page.getByRole('button',{name:'Cấp phát vật tư',exact:true}).click();
 await expect(page.getByRole('dialog').getByRole('heading',{name:'Chưa có vật tư trong danh mục'})).toBeVisible();
 await page.getByRole('dialog').getByRole('button',{name:'Hủy',exact:true}).click();
 await page.getByRole('button',{name:'Nhập kho',exact:true}).click();
 await expect(page.getByRole('dialog').getByRole('heading',{name:'Chưa có vật tư trong danh mục'})).toBeVisible();
 await page.unroute(catalogRoute,emptySupplyCatalog);
 await page.getByRole('dialog').getByRole('button',{name:'Thêm vật tư',exact:true}).click();
 let dialog=page.getByRole('dialog');const material=stamp();await dialog.getByLabel('Mã',{exact:false}).fill(material);await dialog.getByLabel('Tên',{exact:false}).fill(material);await save(page);await expect(dialog).toHaveCount(0);
 await page.getByRole('button',{name:'Nhập kho',exact:true}).click();dialog=page.getByRole('dialog');await dialog.getByRole('combobox',{name:'Vật tư',exact:false}).selectOption({label:`${material} · ${material}`});await dialog.getByLabel('Số lượng').fill('10');await dialog.getByLabel('Chứng từ / lý do nhập').fill('Nhập vật tư kiểm thử');await save(page);await expect(dialog).toHaveCount(0);
 await page.getByRole('button',{name:'Cấp phát vật tư',exact:true}).click();dialog=page.getByRole('dialog');await dialog.getByRole('combobox',{name:'Vật tư',exact:false}).selectOption({label:`${material} · ${material}`});await dialog.getByLabel('Số lượng').fill('3');await dialog.getByRole('combobox',{name:/Khoa nhận/}).selectOption(String(dep.id));await dialog.getByLabel('Chứng từ / lý do cấp phát').fill('Cấp cho khoa kiểm thử');await save(page);await expect(dialog).toHaveCount(0);
 await expect(page.getByRole('row').filter({hasText:material})).toContainText('7');await page.screenshot({path:'../.runtime/workspace-e2e-stock.png',fullPage:true});
 await page.getByRole('link',{name:'Bảo hành / bảo trì',exact:true}).click();await page.getByRole('button',{name:'Kế hoạch bảo trì',exact:true}).click();await page.getByRole('button',{name:'Thêm mới',exact:true}).click();dialog=page.getByRole('dialog');await dialog.getByRole('textbox',{name:'Tìm thiết bị',exact:true}).fill(eq.code);await dialog.getByRole('combobox',{name:'Thiết bị',exact:true}).selectOption(String(eq.id));await dialog.getByLabel('Công việc bảo trì').fill(`Bảo trì ${eq.code}`);await dialog.getByLabel('Chu kỳ').fill('6');await save(page);await expect(dialog).toHaveCount(0);
 let row=page.getByRole('row').filter({hasText:`Bảo trì ${eq.code}`});await row.getByRole('button',{name:'Ghi bảo trì'}).click();dialog=page.getByRole('dialog');await dialog.getByRole('combobox',{name:'Kết quả'}).selectOption('DAT');await dialog.getByLabel('Công việc và kết quả').fill('Kiểm tra nguồn và hoạt động');await save(page);await expect(dialog).toHaveCount(0);
 await page.getByRole('button',{name:'Kiểm định',exact:true}).click();await page.getByRole('button',{name:'Thêm mới',exact:true}).click();dialog=page.getByRole('dialog');await dialog.getByRole('textbox',{name:'Tìm thiết bị',exact:true}).fill(eq.code);await dialog.getByRole('combobox',{name:'Thiết bị',exact:true}).selectOption(String(eq.id));await dialog.getByLabel('Đơn vị kiểm định').fill('Đơn vị demo');await dialog.getByLabel('Số chứng nhận').fill(stamp());await dialog.getByRole('combobox',{name:'Kết quả'}).selectOption('DAT');await save(page);await expect(dialog).toHaveCount(0);
 await page.getByRole('link',{name:'Nghiệp vụ tài sản',exact:true}).click();await page.getByRole('button',{name:'Kiểm kê',exact:true}).click();await page.getByRole('button',{name:'Thêm mới',exact:true}).click();dialog=page.getByRole('dialog');const batch=stamp();await dialog.getByLabel('Tên đợt kiểm kê').fill(batch);await dialog.getByRole('combobox',{name:/Khoa \(bỏ trống/}).selectOption(String(dep.id));await save(page);await expect(dialog).toHaveCount(0);
 row=page.getByRole('row').filter({hasText:batch});await row.getByRole('button',{name:'Kết quả từng thiết bị'}).click();await page.getByRole('dialog').getByRole('button',{name:'Ghi nhận',exact:true}).click();dialog=page.getByRole('dialog').last();await dialog.getByRole('combobox',{name:/Khoa thực tế/}).selectOption(String(dep.id));await dialog.getByRole('combobox',{name:/Trạng thái thực tế/}).selectOption('DANG_SU_DUNG');await save(page);await expect(page.getByRole('dialog')).toHaveCount(1);await page.getByRole('dialog').getByRole('button',{name:'Đóng',exact:true}).click();await row.getByRole('button',{name:'Đóng đợt',exact:true}).click();await save(page);await expect(page.getByRole('dialog')).toHaveCount(0);await expect(row).toContainText('Đã đóng');expect(errors).toEqual([]);
});
test('administration forms create a role and account; a read-only role opens the correct menus',async({page,request})=>{
 test.setTimeout(90000);await login(page);const role=`UI_READ_${Date.now()}`,username=`ui-read-${Date.now()}`;
 await page.getByRole('link',{name:'Vai trò / quyền',exact:true}).click();await page.getByRole('button',{name:'Thêm mới',exact:true}).click();let dialog=page.getByRole('dialog');await dialog.getByLabel('Mã vai trò').fill(role);await dialog.getByRole('listbox',{name:/Quyền thao tác/}).selectOption({label:'Đọc hồ sơ thiết bị'});await save(page);await expect(dialog).toHaveCount(0);
 await page.getByRole('link',{name:'Tài khoản',exact:true}).click();await page.getByRole('button',{name:'Thêm mới',exact:true}).click();dialog=page.getByRole('dialog');await dialog.getByLabel('Tên đăng nhập').fill(username);await dialog.getByLabel('Họ tên').fill(username);await dialog.getByLabel('Email').fill(`${username}@example.test`);await dialog.getByLabel('Mật khẩu khởi tạo').fill(password);await dialog.getByRole('listbox',{name:/Vai trò/}).selectOption({label:role});await save(page);await expect(dialog).toHaveCount(0);
 await page.getByRole('button',{name:'Đăng xuất',exact:true}).click();await login(page,username);await expect(page.getByRole('alert')).toHaveCount(0);await expect(page.getByRole('link',{name:'Thiết bị y tế',exact:true})).toBeVisible();await expect(page.getByRole('link',{name:'Yêu cầu sửa chữa',exact:true})).toHaveCount(0);await page.getByRole('link',{name:'Tài khoản của tôi',exact:true}).click();await page.getByRole('button',{name:'Hồ sơ cá nhân',exact:true}).click();dialog=page.getByRole('dialog');await dialog.getByLabel('Họ tên').fill(`Người dùng ${username}`);await save(page);await expect(dialog).toHaveCount(0);await expect(page.getByRole('alert')).toHaveCount(0);
});
test('editing equipment preserves an existing inactive provider reference',async({page,request})=>{
 const {eq}=await setup(request);const auth=await(await request.post('/api/v1/auth/login',{data:{username:'admin',password}})).json(),headers={Authorization:`Bearer ${auth.accessToken}`};
 const provider=await(await request.post('/api/v1/administration/catalogs/providers',{headers,data:{code:stamp(),name:'NCC đã ngừng hoạt động',isActive:false}})).json();expect(provider.id).toBeTruthy();
 const current=await(await request.get(`/api/v1/equipments/${eq.id}`,{headers})).json();const update=await request.put(`/api/v1/equipments/${eq.id}`,{headers,data:{...current,providerId:provider.id}});expect(update.status()).toBe(200);
 await login(page);await page.getByRole('link',{name:'Thiết bị y tế',exact:true}).click();await page.getByRole('textbox',{name:'Tìm thiết bị',exact:true}).fill(eq.code);await page.getByRole('button',{name:'Tìm',exact:true}).click();const row=page.getByRole('row').filter({hasText:eq.code});await row.getByRole('button',{name:'Sửa hồ sơ',exact:true}).click();const dialog=page.getByRole('dialog');await expect(dialog.getByRole('combobox',{name:'Nhà cung cấp',exact:true})).toHaveValue(String(provider.id));await dialog.getByLabel('Model',{exact:true}).fill('Giữ nguồn tài sản');await dialog.getByRole('button',{name:'Lưu hồ sơ'}).click();await expect(dialog).toHaveCount(0);
 const actual=await(await request.get(`/api/v1/equipments/${eq.id}`,{headers})).json();expect(actual.providerId).toBe(provider.id);await request.post('/api/v1/auth/logout',{headers});
});
test('asset approval, scoped staff access and account sessions are usable',async({page,request})=>{
 test.setTimeout(150000);const {dep,eq,deps}=await setup(request);await login(page);
 await page.getByRole('link',{name:'Nghiệp vụ tài sản',exact:true}).click();await page.getByRole('button',{name:'Điều chuyển',exact:true}).click();await page.getByRole('button',{name:'Thêm mới',exact:true}).click();let dialog=page.getByRole('dialog');await dialog.getByRole('textbox',{name:'Tìm thiết bị',exact:true}).fill(eq.code);await dialog.getByRole('combobox',{name:'Thiết bị',exact:true}).selectOption(String(eq.id));const target=deps.find(d=>d.id!==dep.id);await dialog.getByRole('combobox',{name:'Khoa nhận',exact:false}).selectOption(String(target.id));await dialog.getByLabel('Lý do điều chuyển').fill('Điều chuyển kiểm thử giao diện');await save(page);await expect(dialog).toHaveCount(0);
 let row=page.getByRole('row').filter({hasText:eq.code});await row.getByRole('button',{name:'Duyệt',exact:true}).click();await save(page);await expect(dialog).toHaveCount(0);await expect(row).toContainText('Đã duyệt');
 await page.getByRole('link',{name:'Tài khoản của tôi',exact:true}).click();await expect(page.getByRole('heading',{name:'Phiên truy cập',exact:true})).toBeVisible();await expect(page.getByRole('row').filter({hasText:'MedEquip Web'}).first()).toContainText('Có');
 await page.getByRole('button',{name:'Đăng xuất',exact:true}).click();await login(page,'staff');await expect(page.getByRole('link',{name:'Kho vật tư',exact:true})).toHaveCount(0);await expect(page.getByRole('link',{name:'Tài khoản',exact:true})).toHaveCount(0);
 await page.getByRole('link',{name:'Nghiệp vụ tài sản',exact:true}).click();await expect(page.getByRole('button',{name:'Kiểm kê',exact:true})).toHaveCount(0);await page.getByRole('button',{name:'Thêm mới',exact:true}).click();dialog=page.getByRole('dialog');const title=stamp();await dialog.getByRole('combobox',{name:'Khoa đề xuất',exact:false}).selectOption({index:1});await dialog.getByLabel('Nhu cầu mua sắm').fill(title);await dialog.getByLabel('Kinh phí dự kiến').fill('50000');await save(page);await expect(dialog).toHaveCount(0);row=page.getByRole('row').filter({hasText:title});await expect(row).toContainText('Chờ duyệt');await expect(row.getByRole('button',{name:'Duyệt',exact:true})).toHaveCount(0);
});
