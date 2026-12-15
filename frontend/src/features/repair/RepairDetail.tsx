import { useEffect, useState, type FormEvent } from 'react';
import { api } from '../../lib/api';
import type { Repair, User } from '../../lib/types';
import { date, priorities, repairStatuses, vietnamToday } from '../../lib/format';
import { RepairAttempt } from './RepairAttempt';
import { Badge, ErrorNotice, Icon, Loading, Modal } from '../../components/UI';

export function RepairDetail({ id, user, onClose, onChanged, notify }: { id: number; user: User; onClose: () => void; onChanged: () => void; notify: (s: string) => void }) {
  const [data, setData] = useState<Repair>(); const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false); const [reload, setReload] = useState(0);
  useEffect(() => { let active = true; setError(undefined); setData(undefined);
    api<Repair>(`/repair-requests/${id}`).then(r => { if (active) setData(r); }).catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, [id, reload]);
  const [outcome,setOutcome]=useState('PHUC_HOI');
  const [nextStep,setNextStep]=useState('CHO_TIEP_TUC');
  const terminal=outcome==='CHUA_PHUC_HOI' && nextStep==='KHONG_THE_SUA';
  const waiting=data && ['CHO_TIEP_TUC','CHO_LINH_KIEN','CHO_DON_VI_NGOAI'].includes(data.status);
  const process = user.permissions.includes('REPAIR_PROCESS');
  const attempt = data?.repairs?.at(-1);
  const assigned = attempt?.performedByUserId === user.id;
  const canReview = user.permissions.includes('REPAIR_REVIEW') && attempt?.performedByUserId !== user.id && attempt?.completedByUserId !== user.id;
  async function decide(action: 'review'|'receive', body: Record<string, unknown>) {
    if (!data) return;
    setBusy(true); setError(undefined);
    try {
      const updated = await api<Repair>(`/repair-requests/${id}/${action}`, { method: 'POST', body: { ...body, version: data.version } });
      setData(updated); onChanged(); notify(action === 'receive' ? 'Đã xác nhận khoa nhận lại thiết bị.' : 'Đã ghi kết quả nghiệm thu.');
    } catch (e) { setError(e); } finally { setBusy(false); }
  }
  async function accept() {
    setBusy(true); setError(undefined);
    try { const updated = await api<Repair>(`/repair-requests/${id}/accept`, { method: 'POST' }); setOutcome('PHUC_HOI'); setNextStep('CHO_TIEP_TUC'); setData(updated); onChanged(); notify('Đã tiếp nhận yêu cầu. Thiết bị chuyển sang đang sửa chữa.'); }
    catch (e) { setError(e); }
    finally { setBusy(false); }
  }
  async function complete(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); if (!data) return; const form = new FormData(event.currentTarget); setBusy(true); setError(undefined);
    try {
      const updated = await api<Repair>(`/repair-requests/${id}/complete`, { method: 'POST', body: {
        version: data.version, repairCost: Number(form.get('repairCost')), repairDetails: form.get('repairDetails'), resultStatus: form.get('resultStatus'),
        nextStep: form.get('nextStep'), followUpDate: form.get('followUpDate'),
      } });
      setData(updated); onChanged(); notify(updated.status === 'CHO_NGHIEM_THU' ? 'Đã chuyển phiếu sang chờ nghiệm thu.' : 'Đã lưu kết quả chưa phục hồi.');
    } catch (e) { setError(e); }
    finally { setBusy(false); }
  }
  return <Modal title={`Yêu cầu sửa chữa #${id}`} subtitle={data ? `${data.equipmentCode} · ${data.equipmentTitle}` : 'Chi tiết và tiến trình xử lý'} onClose={() => { if (!busy) onClose(); }} wide>
    <div className="modal-body"><ErrorNotice error={error}/>{!!error && <button className="button secondary compact" disabled={busy} onClick={() => setReload(x => x + 1)}><Icon name="refresh" size={15}/>Tải lại phiếu</button>}
      {!data ? !error && <Loading/> : <>
        <div className="detail-top"><Badge status={data.status}/><span className={`priority priority-${data.priority}`}>Ưu tiên {priorities[data.priority]}</span></div>
        <dl className="detail-grid"><div><dt>Thời gian báo</dt><dd>{date(data.requestDate)}</dd></div><div><dt>Người báo</dt><dd>Tài khoản #{data.requestedByUserId}</dd></div></dl>
        <div className="issue-box"><h3>Mô tả sự cố</h3><p>{data.issueDescription}</p></div>
        {data.status === 'CHO_XU_LY' && (process ? <div className="action-box"><div><h3>Tiếp nhận xử lý</h3><p>Bạn sẽ là kỹ thuật viên phụ trách yêu cầu này.</p></div><button className="button primary" disabled={busy} onClick={accept}>{busy ? 'Đang xử lý…' : 'Tiếp nhận sửa chữa'}</button></div> : <div className="notice info">Yêu cầu đang chờ kỹ thuật viên tiếp nhận.</div>)}
        {waiting && <div className="action-box">
          <div><h3>{repairStatuses[data.status]}</h3>
            <p>{data.responsibleName || 'Kỹ thuật viên phụ trách'} · {data.followUpDate ? 'Hẹn xử lý '+date(data.followUpDate) : 'Chưa có ngày hẹn'}</p>
          </div>
          {process && <button className="button primary" disabled={busy} onClick={accept}>Tiếp tục sửa chữa</button>}
        </div>}
        {data.status==='KHONG_THE_SUA' && <p className="notice info">Đã kết thúc xử lý kỹ thuật. Máy vẫn hỏng. Nếu cần thanh lý, quản lý lập phiếu riêng.</p>}
        {data.status === 'DANG_SUA' && process && assigned && <form onSubmit={complete} className="completion-form">
          <h3>Ghi nhận kết quả sửa chữa</h3>
          <div className="form-grid">
            <label>Kết quả *<select name="resultStatus" value={outcome} onChange={e=>setOutcome(e.target.value)}>
              <option value="PHUC_HOI">Đã phục hồi, chuyển nghiệm thu</option>
              <option value="CHUA_PHUC_HOI">Chưa phục hồi</option>
            </select></label>
            <label>Chi phí sửa chữa (VNĐ) *<input type="number" name="repairCost" min="0" max="9999999999999.99" step="0.01" required defaultValue="0"/></label>
            {outcome==='CHUA_PHUC_HOI' && <>
              <label>Hướng xử lý *<select name="nextStep" value={nextStep} onChange={e=>setNextStep(e.target.value)}>
                <option value="CHO_TIEP_TUC">Chờ xử lý tiếp</option>
                <option value="CHO_LINH_KIEN">Chờ linh kiện</option>
                <option value="CHO_DON_VI_NGOAI">Chờ đơn vị bên ngoài</option>
                <option value="KHONG_THE_SUA">Không thể sửa, đề nghị thanh lý</option>
              </select></label>
              {!terminal && <label>Ngày hẹn xử lý *<input type="date" name="followUpDate" required min={vietnamToday()}/></label>}
            </>}
          </div>
          <label>{terminal ? 'Lý do không thể sửa' : 'Nội dung thực hiện'} *<textarea name="repairDetails" required maxLength={500} rows={3} placeholder="Ghi rõ hạng mục kiểm tra, sửa chữa và kết quả…"/></label>
          <p className="form-hint">{outcome==='PHUC_HOI' ? 'Thiết bị phục hồi cần nghiệm thu và bàn giao cho khoa trước khi sử dụng lại.' :
            terminal ? 'Phiếu sẽ kết thúc. Máy vẫn hỏng và chưa được thanh lý.' : 'Phiếu vẫn mở. Kỹ thuật viên có thể tiếp tục trên cùng phiếu khi đến hẹn.'}</p>
          <button className="button primary" disabled={busy}>{busy ? 'Đang lưu…' : outcome==='PHUC_HOI' ? 'Hoàn tất sửa chữa' : terminal ? 'Kết thúc phiếu' : 'Lưu lịch hẹn'}</button>
        </form>}
        {data.status === 'DANG_SUA' && (!process || !assigned) && <div className="notice info">Kỹ thuật viên đã tiếp nhận đang xử lý yêu cầu. Chỉ kỹ thuật viên đã tiếp nhận được ghi kết quả.</div>}
        {data.status === 'CHO_NGHIEM_THU' && (canReview ? <form className="completion-form" onSubmit={event => {
          event.preventDefault(); const fields = new FormData(event.currentTarget);
          void decide('review', { result: fields.get('result'), note: fields.get('note') });
        }}>
          <h3>Nghiệm thu sau sửa chữa</h3>
          <label>Kết quả nghiệm thu<select name="result" required defaultValue=""><option value="" disabled>Chọn kết quả</option><option value="DAT">Đạt, bàn giao cho khoa</option><option value="KHONG_DAT">Không đạt, trả lại để sửa</option></select></label>
          <label>Ghi nhận khi kiểm tra<textarea name="note" required maxLength={500} rows={3}/></label>
          <button className="button primary" disabled={busy}>Lưu nghiệm thu</button>
        </form> : <p className="notice info">Thiết bị đang chờ người có quyền nghiệm thu kiểm tra độc lập.</p>)}
        {data.status === 'CHO_BAN_GIAO' && <div className="action-box"><p>Thiết bị đã nghiệm thu đạt, đang chờ khoa quản lý xác nhận nhận máy.</p>
          {data.canReceive && <button className="button primary" disabled={busy} onClick={() => decide('receive', {})}>Xác nhận đã nhận máy</button>}</div>}
        {data.repairs?.map(r => <RepairAttempt key={r.id} attempt={r}/>)}
      </>}
    </div>
  </Modal>;
}
