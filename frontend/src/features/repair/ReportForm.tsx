import { useState, type FormEvent } from 'react';
import { api } from '../../lib/api';
import type { Equipment } from '../../lib/types';
import { ErrorNotice, Modal } from '../../components/UI';

export function ReportForm({ equipment, onClose, onSaved }: { equipment: Equipment; onClose: () => void; onSaved: () => void }) {
  const [busy, setBusy] = useState(false); const [error, setError] = useState<unknown>();
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget); setBusy(true); setError(undefined);
    try { await api('/repair-requests', { method: 'POST', body: { equipmentId: equipment.id, issueDescription: form.get('issueDescription'), priority: form.get('priority') } }); onSaved(); }
    catch (e) { setError(e); setBusy(false); }
  }
  return <Modal title="Báo hỏng thiết bị" subtitle={`${equipment.code} · ${equipment.title}`} onClose={() => { if (!busy) onClose(); }}>
    <form onSubmit={submit}><div className="modal-body"><ErrorNotice error={error}/><label>Mô tả sự cố *<textarea name="issueDescription" required maxLength={500} rows={4} placeholder="Mô tả hiện tượng, thời điểm phát hiện và tình trạng thiết bị…"/></label>
      <label>Mức độ ưu tiên<select name="priority" defaultValue="TRUNG_BINH"><option value="THAP">Thấp</option><option value="TRUNG_BINH">Trung bình</option><option value="CAO">Cao</option></select></label>
      <div className="notice info">Sau khi gửi, thiết bị chuyển sang “Báo hỏng”. Người báo và thời gian được hệ thống tự ghi nhận.</div></div>
      <div className="modal-actions"><button type="button" className="button secondary" disabled={busy} onClick={onClose}>Hủy</button><button className="button primary" disabled={busy}>{busy ? 'Đang gửi…' : 'Gửi yêu cầu sửa chữa'}</button></div>
    </form>
  </Modal>;
}
