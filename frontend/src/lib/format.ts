export const equipmentStatuses: Record<string, string> = {
  CHUA_SU_DUNG: 'Chưa sử dụng', DANG_SU_DUNG: 'Đang sử dụng', HONG: 'Báo hỏng', BAO_TRI: 'Đang sửa chữa', DA_THANH_LY: 'Đã thanh lý',
};
export const repairStatuses: Record<string, string> = { CHO_XU_LY: 'Chờ tiếp nhận', DANG_SUA: 'Đang sửa chữa', CHO_NGHIEM_THU: 'Chờ nghiệm thu', CHO_BAN_GIAO: 'Chờ khoa nhận lại', DA_XU_LY: 'Đã hoàn tất' };
export const priorities: Record<string, string> = { CAO: 'Cao', TRUNG_BINH: 'Trung bình', THAP: 'Thấp' };
export const roleNames: Record<string, string> = { ADMIN: 'Quản trị viên', EQUIPMENT_MANAGER: 'Quản lý thiết bị', DEPARTMENT_STAFF: 'Nhân viên khoa', TECHNICIAN: 'Kỹ thuật viên' };
export const money = (value?: number | null) => value == null ? 'Chưa cập nhật' : new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 2 }).format(value);
export const date = (value?: string | null) => value ? new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value)) : '—';
export const text = (value?: string | null) => value || 'Chưa cập nhật';
