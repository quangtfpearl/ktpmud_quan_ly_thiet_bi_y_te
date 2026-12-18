export const equipmentStatuses: Record<string, string> = {
  TAM_NGUNG: 'Tạm ngừng sử dụng', CHUA_SU_DUNG: 'Chưa sử dụng', DANG_SU_DUNG: 'Đang sử dụng', HONG: 'Báo hỏng', BAO_TRI: 'Đang sửa chữa', DA_THANH_LY: 'Đã ngừng sử dụng (cũ)',
};
export const repairStatuses: Record<string, string> = { CHO_XU_LY: 'Chờ tiếp nhận', DANG_SUA: 'Đang sửa chữa', CHO_NGHIEM_THU: 'Chờ nghiệm thu', CHO_BAN_GIAO: 'Chờ khoa nhận lại', CHO_LINH_KIEN: 'Chờ linh kiện', CHO_DON_VI_NGOAI: 'Chờ đơn vị ngoài', CHO_TIEP_TUC: 'Chờ xử lý tiếp', KHONG_THE_SUA: 'Không thể sửa', DA_XU_LY: 'Đã hoàn tất' };
export const priorities: Record<string, string> = { CAO: 'Cao', TRUNG_BINH: 'Trung bình', THAP: 'Thấp' };
export const roleNames: Record<string, string> = { ADMIN: 'Quản trị hệ thống', DIRECTOR: 'Ban giám đốc', EQUIPMENT_MANAGER: 'Quản lý thiết bị', DEPARTMENT_STAFF: 'Nhân viên khoa', TECHNICIAN: 'Kỹ thuật viên' };
export const money = (value?: number | null) => value == null ? 'Chưa cập nhật' : new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 2 }).format(value);
export const vietnamToday = () => new Intl.DateTimeFormat('sv-SE', {timeZone:'Asia/Ho_Chi_Minh'}).format(new Date());
export const date = (value?: string | null) => value?.length === 10 ? value.split('-').reverse().join('/') : value ? new Intl.DateTimeFormat('vi-VN', { dateStyle: 'short', timeStyle: 'short' }).format(new Date(value)) : '—';
export const text = (value?: string | null) => value || 'Chưa cập nhật';
