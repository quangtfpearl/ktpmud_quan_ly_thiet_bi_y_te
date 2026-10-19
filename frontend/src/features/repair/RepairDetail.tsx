import { useEffect, useState, type FormEvent } from 'react';
import { api } from '../../lib/api';
import type { Repair, User } from '../../lib/types';
import { date, money, priorities } from '../../lib/format';
import { Badge, ErrorNotice, Icon, Loading, Modal } from '../../components/UI';

export function RepairDetail({ id, user, onClose, onChanged, notify }: { id: number; user: User; onClose: () => void; onChanged: () => void; notify: (s: string) => void }) {
  const [data, setData] = useState<Repair>(); const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false); const [reload, setReload] = useState(0);
  useEffect(() => { let active = true; setError(undefined); setData(undefined);
    api<Repair>(`/repair-requests/${id}`).then(r => { if (active) setData(r); }).catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, [id, reload]);
  const process = user.permissions.includes('REPAIR_PROCESS');
  const assigned = data?.repairs?.some(r => r.performedByUserId === user.id) || user.roles.includes('ADMIN');
  async function accept() {
    setBusy(true); setError(undefined);
    try { const updated = await api<Repair>(`/repair-requests/${id}/accept`, { method: 'POST' }); setData(updated); onChanged(); notify('Đã tiếp nhận yêu cầu. Thiết bị chuyển sang đang sửa chữa.'); }
    catch (e) { setError(e); }
    finally { setBusy(false); }
  }
  async function complete(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (!data) return; const form = new FormData(event.currentTarget); setBusy(true); setError(undefined);
    try {
      const updated = await api<Repair>(`/repair-requests/${id}/complete`, { method: 'POST', body: {
        version: data.version, repairCost: Number(form.get('repairCost')), repairDetails: form.get('repairDetails'), resultStatus: form.get('resultStatus'),
      } });
      setData(updated); onChanged(); notify('Đã lưu kết quả và hoàn tất yêu cầu sửa chữa.');
    } catch (e) { setError(e); }
    finally { setBusy(false); }
  }
  return <Modal title={`Yêu cầu sửa chữa #${id}`} subtitle={data ? `${data.equipmentCode} · ${data.equipmentTitle}` : 'Chi tiết và tiến trình xử lý'} onClose={() => { if (!busy) onClose(); }} wide>
    <div className="modal-body"><ErrorNotice error={error}/>{!!error && <button className="button secondary compact" disabled={busy} onClick={() => setReload(x => x + 1)}><Icon name="refresh" size={15}/>Tải lại phiếu</button>}
      {!data ? !error && <Loading/> : <>
        <div className="detail-top"><Badge status={data.status}/><span className={`priority priority-${data.priority}`}>Ưu tiên {priorities[data.priority]}</span></div>
        <dl className="detail-grid"><div><dt>Thời gian báo</dt><dd>{date(data.requestDate)}</dd></div><div><dt>Người báo</dt><dd>Tài khoản #{data.requestedByUserId}</dd></div></dl>
        <div className="issue-box"><h3>Mô tả sự cố</h3><p>{data.issueDescription}</p></div>
        <ol className="progress-steps"><li className="done">Đã ghi nhận</li><li className={data.status !== 'CHO_XU_LY' ? 'done' : ''}>Tiếp nhận</li><li className={data.status === 'DA_XU_LY' ? 'done' : ''}>Hoàn tất</li></ol>
        {data.status === 'CHO_XU_LY' && (process ? <div className="action-box"><div><h3>Tiếp nhận xử lý</h3><p>Bạn sẽ là kỹ thuật viên phụ trách yêu cầu này.</p></div><button className="button primary" disabled={busy} onClick={accept}>{busy ? 'Đang xử lý…' : 'Tiếp nhận sửa chữa'}</button></div> : <div className="notice info">Yêu cầu đang chờ kỹ thuật viên tiếp nhận.</div>)}
        {data.status === 'DANG_SUA' && process && assigned && <form onSubmit={complete} className="completion-form"><h3>Ghi nhận kết quả sửa chữa</h3><div className="form-grid"><label>Kết quả *<select name="resultStatus" defaultValue="PHUC_HOI"><option value="PHUC_HOI">Đã phục hồi — có thể sử dụng</option><option value="CHUA_PHUC_HOI">Chưa phục hồi — vẫn hỏng</option></select></label><label>Chi phí sửa chữa (VNĐ) *<input type="number" name="repairCost" min="0" max="9999999999999.99" step="0.01" required defaultValue="0"/></label></div><label>Nội dung thực hiện *<textarea name="repairDetails" required maxLength={500} rows={3} placeholder="Ghi rõ hạng mục kiểm tra, sửa chữa và kết quả…"/></label><p className="form-hint">Thời gian hoàn tất được ghi tự động. Nếu chưa phục hồi, thiết bị vẫn ở trạng thái báo hỏng.</p><button className="button primary" disabled={busy}><Icon name="check" size={18}/>{busy ? 'Đang lưu…' : 'Hoàn tất sửa chữa'}</button></form>}
        {data.status === 'DANG_SUA' && (!process || !assigned) && <div className="notice info">Kỹ thuật viên đã tiếp nhận đang xử lý yêu cầu. Chỉ người phụ trách hoặc quản trị viên được ghi kết quả.</div>}
        {data.repairs?.map(r => <div className="repair-result" key={r.id}><strong>{r.resultStatus === 'PHUC_HOI' ? 'Kết quả: Đã phục hồi' : r.resultStatus === 'CHUA_PHUC_HOI' ? 'Kết quả: Chưa phục hồi' : 'Thông tin tiếp nhận'}</strong><p>{r.repairDetails || 'Đang chờ ghi nhận kết quả sửa chữa.'}</p><small>Kỹ thuật viên #{r.performedByUserId} · Bắt đầu: {date(r.startDate)}</small>{r.completedDate && <small>Hoàn tất: {date(r.completedDate)} · Chi phí: {money(r.repairCost)}</small>}</div>)}
      </>}
    </div>
  </Modal>;
}
