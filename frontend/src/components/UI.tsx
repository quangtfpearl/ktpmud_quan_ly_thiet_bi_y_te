import { useEffect, useRef, type ReactNode } from 'react';
import { equipmentStatuses, repairStatuses } from '../lib/format';

const paths: Record<string, ReactNode> = {
  grid: <><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></>,
  equipment: <><rect x="3" y="4" width="18" height="13" rx="2"/><path d="M8 21h8m-4-4v4M6 10h3l2-3 2 7 2-4h3"/></>,
  wrench: <path d="m14.5 6.5 3 3 3.5-1a7 7 0 0 1-8.6 8.1l-6 6a2.1 2.1 0 0 1-3-3l6-6A7 7 0 0 1 17.5 5z" transform="translate(0 -2)"/>,
  search: <><circle cx="10.5" cy="10.5" r="6.5"/><path d="m16 16 5 5"/></>,
  plus: <path d="M12 5v14M5 12h14"/>,
  arrow: <path d="m9 5 7 7-7 7"/>,
  refresh: <><path d="M20 8a8 8 0 1 0 0 8M20 3v5h-5"/></>,
  logout: <><path d="M9 4H4v16h5m6-12 4 4-4 4m-6-4h10"/></>,
  check: <path d="m5 12 4 4L19 6"/>,
  alert: <><path d="M12 3 2 21h20L12 3zM12 9v5m0 3v1"/></>,
  clock: <><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></>,
  close: <path d="m6 6 12 12M6 18 18 6"/>,
  shield: <><path d="m12 3 8 3v6c0 5-8 9-8 9s-8-4-8-9V6z"/><path d="m8 12 3 3 5-6"/></>,
  eye: <><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/></>,
  building: <><path d="M5 21V3h14v18M2 21h20M9 7h1m4 0h1M9 11h1m4 0h1M9 15h1m4 0h1M10 21v-3h4v3"/></>,
};
export function Icon({ name, size = 20 }: { name: string; size?: number }) {
  return <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{paths[name] || paths.equipment}</svg>;
}
export function Logo() { return <span className="brand"><span className="brand-mark">✚</span><span>MedEquip<small>QUẢN LÝ THIẾT BỊ Y TẾ</small></span></span>; }
export function Badge({ status }: { status: string }) { return <span className={`badge status-${status}`}><i/>{equipmentStatuses[status] || repairStatuses[status] || status}</span>; }
export function ErrorNotice({ error }: { error: unknown }) {
  if (!error) return null;
  const e = error as { message?: string; fields?: Record<string, string> };
  const labels: Record<string, string> = { code: 'Mã thiết bị', title: 'Tên thiết bị', departmentId: 'Khoa/phòng', deviceId: 'Loại thiết bị', issueDescription: 'Mô tả sự cố', repairDetails: 'Nội dung sửa chữa', repairCost: 'Chi phí', version: 'Phiên bản dữ liệu' };
  return <div role="alert" className="notice error"><Icon name="alert"/><div>{e.message || 'Có lỗi xảy ra. Vui lòng thử lại.'}{e.fields && Object.entries(e.fields).map(([key, value]) => <small key={key}>{labels[key] || key}: {value}</small>)}</div></div>;
}
export function Empty({ title = 'Chưa có dữ liệu', detail = 'Thử thay đổi bộ lọc hoặc tải lại danh sách.' }: { title?: string; detail?: string }) {
  return <div className="empty"><span><Icon name="equipment" size={30}/></span><h3>{title}</h3><p>{detail}</p></div>;
}
export function Loading() { return <div className="loading" role="status"><span className="spinner"/> Đang tải dữ liệu…</div>; }
export function Modal({ title, subtitle, onClose, children, wide = false }: { title: string; subtitle?: string; onClose: () => void; children: ReactNode; wide?: boolean }) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => { const dialog = ref.current!; dialog.showModal(); return () => dialog.close(); }, []);
  return <dialog ref={ref} className={`modal ${wide ? 'wide' : ''}`} onCancel={event => { event.preventDefault(); onClose(); }}>
    <div className="modal-head"><div><h2>{title}</h2>{subtitle && <p>{subtitle}</p>}</div><button className="icon-button" aria-label="Đóng" onClick={onClose}><Icon name="close"/></button></div>
    {children}
  </dialog>;
}
export function Pagination({ page, pages, total, onPage }: { page: number; pages: number; total: number; onPage: (p: number) => void }) {
  return <div className="pagination"><span>{total} kết quả · Trang {pages ? page + 1 : 0}/{pages}</span><div><button className="button secondary compact" disabled={page === 0} onClick={() => onPage(page - 1)}>Trước</button><button className="button secondary compact" disabled={page + 1 >= pages} onClick={() => onPage(page + 1)}>Sau</button></div></div>;
}
