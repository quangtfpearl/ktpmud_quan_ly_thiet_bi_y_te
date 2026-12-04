import { test, expect } from '@playwright/test';
import { readFileSync } from 'node:fs';

// Secret is read locally, never printed, embedded into assets or recorded in a trace.
const password = readFileSync(new URL('../../../.env.local', import.meta.url), 'utf8')
  .split(/\r?\n/).find(line => line.startsWith('APP_DEMO_PASSWORD='))?.split('=').slice(1).join('=');

async function login(page, username) {
  await page.goto('/');
  await page.getByLabel('Tên đăng nhập', { exact: true }).fill(username);
  await page.getByLabel('Mật khẩu', { exact: true }).fill(password);
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Tổng quan vận hành' })).toBeVisible();
  await expect(page.getByText('Đang tải dữ liệu…')).toHaveCount(0);
}
async function logout(page) {
  await page.getByRole('button', { name: 'Đăng xuất', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Chào mừng trở lại' })).toBeVisible();
}

test('real API: create/edit equipment, staff report, technician accept/complete, history and logout', async ({ page, request }) => {
  expect(password, 'Local demo password is configured').toBeTruthy();
  const errors = []; page.on('pageerror', error => errors.push(error.message));
  const seedLogin = await request.post('/api/v1/auth/login', { data: { username: 'staff', password, deviceName: 'Frontend E2E setup' } });
  expect(seedLogin.status()).toBe(200);
  const setup = await seedLogin.json();
  const scopedResponse = await request.get('/api/v1/equipments', { headers: { Authorization: `Bearer ${setup.accessToken}` } });
  const scoped = await scopedResponse.json();
  const departmentId = scoped.items[0].departmentId;
  const deps = await request.get('/api/v1/departments', { headers: { Authorization: `Bearer ${setup.accessToken}` } });
  const departmentName = (await deps.json()).find(d => d.id === departmentId).name;
  await request.post('/api/v1/auth/logout', { headers: { Authorization: `Bearer ${setup.accessToken}` } });
  const code = `UI-E2E-${Date.now()}`;
  const title = `Thiết bị kiểm thử giao diện ${code}`;

  await login(page, 'admin');
  await page.getByRole('link', { name: 'Thiết bị y tế', exact: true }).click();
  await page.getByRole('button', { name: 'Thêm thiết bị', exact: true }).click();
  const dialog = page.getByRole('dialog');
  await dialog.getByLabel('Mã thiết bị').fill(code);
  await dialog.getByLabel('Tên thiết bị').fill(title);
  await dialog.getByLabel('Khoa/phòng').selectOption({ label: departmentName });
  await dialog.getByLabel('Loại thiết bị').selectOption({ index: 1 });
  await dialog.getByLabel('Model', { exact: true }).fill('UI-DEMO');
  await dialog.getByRole('button', { name: 'Lưu hồ sơ' }).click();
  await expect(dialog).toHaveCount(0);
  await page.getByRole('textbox', { name: 'Tìm thiết bị' }).fill(code);
  await page.getByRole('button', { name: 'Tìm', exact: true }).click();
  let row = page.getByRole('row').filter({ hasText: code });
  await expect(row).toHaveCount(1);
  await row.getByRole('button', { name: 'Sửa hồ sơ' }).click();
  await dialog.getByLabel('Model', { exact: true }).fill('UI-DEMO-UPDATED');
  await dialog.getByRole('button', { name: 'Lưu hồ sơ' }).click();
  await expect(dialog).toHaveCount(0);
  await expect(row).toContainText('UI-DEMO-UPDATED');
  await logout(page);

  await login(page, 'staff');
  await page.getByRole('link', { name: 'Thiết bị y tế', exact: true }).click();
  await expect(page.getByRole('button', { name: 'Thêm thiết bị', exact: true })).toHaveCount(0);
  await page.getByRole('textbox', { name: 'Tìm thiết bị' }).fill(code);
  await page.getByRole('button', { name: 'Tìm', exact: true }).click();
  row = page.getByRole('row').filter({ hasText: code });
  await row.getByRole('button', { name: 'Báo hỏng', exact: true }).click();
  await dialog.getByLabel('Mô tả sự cố').fill('Kiểm thử giao diện: thiết bị không lên nguồn.');
  await dialog.getByLabel('Mức độ ưu tiên').selectOption('CAO');
  await dialog.getByRole('button', { name: 'Gửi yêu cầu sửa chữa' }).click();
  await expect(dialog).toHaveCount(0); await expect(row).toContainText('Báo hỏng');
  // A second open request must surface a useful conflict, not silently succeed.
  await row.getByRole('button', { name: 'Báo hỏng', exact: true }).click();
  await dialog.getByLabel('Mô tả sự cố').fill('Kiểm thử yêu cầu trùng.');
  await dialog.getByRole('button', { name: 'Gửi yêu cầu sửa chữa' }).click();
  await expect(dialog.getByRole('alert')).toContainText('chưa xử lý xong');
  await dialog.getByRole('button', { name: 'Hủy', exact: true }).click();
  await page.getByRole('link', { name: 'Yêu cầu sửa chữa', exact: true }).click();
  await page.getByRole('row').filter({ hasText: code }).getByRole('button', { name: 'Xem chi tiết' }).click();
  await expect(dialog.getByRole('button', { name: 'Tiếp nhận sửa chữa' })).toHaveCount(0);
  await dialog.getByRole('button', { name: 'Đóng', exact: true }).click();
  await logout(page);

  await login(page, 'technician');
  await page.getByRole('link', { name: 'Yêu cầu sửa chữa', exact: true }).click();
  await page.getByRole('row').filter({ hasText: code }).getByRole('button', { name: 'Xem & xử lý' }).click();
  await dialog.getByRole('button', { name: 'Tiếp nhận sửa chữa' }).click();
  await expect(dialog.getByText('Đang sửa chữa', { exact: true })).toBeVisible();
  await dialog.getByLabel('Chi phí sửa chữa').fill('150000');
  await dialog.getByLabel('Nội dung thực hiện').fill('Kiểm thử giao diện: thay dây nguồn, hoạt động trở lại.');
  await dialog.getByRole('button', { name: 'Hoàn tất sửa chữa' }).click();
  await expect(dialog.getByText('Chờ nghiệm thu', { exact: true })).toBeVisible();
  await dialog.getByRole('button', { name: 'Đóng', exact: true }).click();
  await logout(page);
  await login(page, 'manager');
  await page.getByRole('link', { name: 'Yêu cầu sửa chữa', exact: true }).click();
  await page.getByRole('row').filter({ hasText: code }).getByRole('button').first().click();
  await dialog.getByLabel('Kết quả nghiệm thu').selectOption('DAT');
  await dialog.getByLabel('Ghi nhận khi kiểm tra').fill('Đã kiểm tra theo phiếu.');
  await dialog.getByRole('button', { name: 'Lưu nghiệm thu' }).click();
  await expect(dialog.getByText('Chờ khoa nhận lại', { exact: true })).toBeVisible();
  await dialog.getByRole('button', { name: 'Đóng', exact: true }).click();
  await logout(page);
  await login(page, 'staff');
  await page.getByRole('link', { name: 'Yêu cầu sửa chữa', exact: true }).click();
  await page.getByRole('row').filter({ hasText: code }).getByRole('button').first().click();
  await dialog.getByRole('button', { name: 'Xác nhận đã nhận máy' }).click();
  await expect(dialog.getByText('Đã hoàn tất', { exact: true })).toBeVisible();
  await dialog.getByRole('button', { name: 'Đóng', exact: true }).click();
  await page.getByRole('link', { name: 'Thiết bị y tế', exact: true }).click();
  await page.getByRole('textbox', { name: 'Tìm thiết bị' }).fill(code);
  await page.getByRole('button', { name: 'Tìm', exact: true }).click();
  row = page.getByRole('row').filter({ hasText: code });
  await expect(row).toContainText('Đang sử dụng');
  await row.getByRole('button', { name: 'Chi tiết', exact: true }).click();
  await expect(dialog.getByText('Kiểm thử giao diện: thay dây nguồn, hoạt động trở lại.', { exact: true })).toBeVisible();
  await dialog.getByRole('button', { name: 'Đóng', exact: true }).click();
  expect(await page.evaluate(() => [localStorage.length, sessionStorage.length])).toEqual([0, 0]);
  await logout(page); await login(page, 'manager');
  await page.setViewportSize({ width: 1366, height: 920 });
  await page.screenshot({ path: '../.runtime/frontend-overview.png', fullPage: true });
  await page.getByRole('link', { name: 'Thiết bị y tế', exact: true }).click();
  await expect(page.getByText('Đang tải dữ liệu…')).toHaveCount(0);
  await page.screenshot({ path: '../.runtime/frontend-equipments.png', fullPage: true });
  await page.setViewportSize({ width: 390, height: 844 });
  await page.getByRole('link', { name: 'Tổng quan', exact: true }).click();
  await expect(page.getByText('Đang tải dữ liệu…')).toHaveCount(0);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  await page.screenshot({ path: '../.runtime/frontend-mobile.png', fullPage: true });
  await page.reload();
  await expect(page.getByRole('heading', { name: 'Chào mừng trở lại' })).toBeVisible();
  expect(errors).toEqual([]);
});

test('invalid credentials, empty search, backend failure/retry and staff department scope', async ({ page }) => {
  await page.goto('/');
  await page.getByLabel('Tên đăng nhập', { exact: true }).fill('staff');
  await page.getByLabel('Mật khẩu', { exact: true }).fill('incorrect-test-password');
  await page.getByRole('button', { name: 'Đăng nhập', exact: true }).click();
  await expect(page.getByRole('alert')).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Chào mừng trở lại' })).toBeVisible();
  await login(page, 'staff');
  await page.getByRole('link', { name: 'Thiết bị y tế', exact: true }).click();
  await expect(page.getByRole('row').filter({ hasText: 'EQ-DEMO-A' })).toHaveCount(1);
  await expect(page.getByRole('row').filter({ hasText: 'EQ-DEMO-B' })).toHaveCount(0);
  await page.getByRole('textbox', { name: 'Tìm thiết bị' }).fill('NOT-EXISTING-UI-SEARCH');
  await page.getByRole('button', { name: 'Tìm', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Chưa có dữ liệu', exact: true })).toBeVisible();
  await page.getByRole('textbox', { name: 'Tìm thiết bị' }).fill('');
  await page.getByRole('button', { name: 'Tìm', exact: true }).click();
  await expect(page.getByRole('row').filter({ hasText: 'EQ-DEMO-A' })).toHaveCount(1);
  await page.route('**/api/v1/equipments?*', route => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Máy chủ tạm thời không sẵn sàng (kiểm thử).' }) }));
  await page.getByRole('button', { name: 'Tải lại', exact: true }).click();
  await expect(page.getByRole('alert')).toContainText('Máy chủ tạm thời');
  await page.unroute('**/api/v1/equipments?*');
  await page.getByRole('button', { name: 'Tải lại', exact: true }).click();
  await expect(page.getByRole('row').filter({ hasText: 'EQ-DEMO-A' })).toHaveCount(1);
  await logout(page);
});
