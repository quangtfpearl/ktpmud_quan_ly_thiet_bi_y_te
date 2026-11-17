import { useEffect, useState } from 'react';
import { api } from '../../lib/api';
import type { Equipment, History } from '../../lib/types';
import { date, money, text } from '../../lib/format';
import { Badge, Empty, ErrorNotice, Icon, Loading, Modal } from '../../components/UI';
import { Assignees } from './Assignees';

export function EquipmentDetail({ id, onClose, onReport, canAssign=false }: { id: number; onClose: () => void; onReport?: (e: Equipment) => void;canAssign?:boolean }) {
  const [assignees,setAssignees]=useState(false);
  const [data, setData] = useState<{ equipment: Equipment; history: History }>();
  const [error, setError] = useState<unknown>();
  const [attempt, setAttempt] = useState(0);
  useEffect(() => { let active = true; setData(undefined); setError(undefined);
    Promise.all([api<Equipment>(`/equipments/${id}`), api<History>(`/equipments/${id}/history`)])
      .then(([equipment, history]) => { if (active) setData({ equipment, history }); }).catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, [id, attempt]);
  const e = data?.equipment;
  return <><Modal title={e?.title || 'Hồ sơ thiết bị'} subtitle={e ? `${e.code} · ${e.departmentName}` : 'Thông tin và lịch sử sửa chữa'} onClose={onClose} wide>
    <div className="modal-body"><ErrorNotice error={error}/>{error ? <button className="button secondary" onClick={() => setAttempt(n => n + 1)}>Thử lại</button> : !data ? <Loading/> : <>
      <div className="detail-top"><Badge status={data.equipment.status}/>{onReport && e?.status !== 'DA_THANH_LY' && <button className="button secondary compact" onClick={() => onReport(data.equipment)}><Icon name="alert" size={16}/>Báo hỏng</button>}</div>
      <dl className="detail-grid">{[
        ['Loại thiết bị', e?.deviceName], ['Model', text(e?.model)], ['Số serial', text(e?.serial)], ['Hãng sản xuất', text(e?.manufacturer)],
        ['Xuất xứ', text(e?.origin)], ['Giá nhập', money(e?.importPrice)],
      ].map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}</dl>
      <button className="button secondary" onClick={()=>setAssignees(true)}>Người phụ trách / vận hành</button>
      <h3 className="section-title">Lịch sử sự cố & sửa chữa <span>{data.history.requests.length}</span></h3>
      {data.history.requests.length === 0 ? <Empty title="Chưa ghi nhận sự cố" detail="Các yêu cầu sửa chữa sẽ xuất hiện tại đây."/> : <div className="timeline">{data.history.requests.map(r => <article key={r.id}><span className="timeline-dot"/><div className="timeline-head"><strong>Yêu cầu #{r.id}</strong><Badge status={r.status}/></div><time>{date(r.requestDate)} · Người báo #{r.requestedByUserId}</time><p>{r.issueDescription}</p>{data.history.repairs.filter(x => x.repairRequestId === r.id).map(x => <div className="repair-result" key={x.id}><strong>{x.resultStatus === 'PHUC_HOI' ? 'Đã phục hồi' : x.resultStatus === 'CHUA_PHUC_HOI' ? 'Chưa phục hồi' : 'Đang thực hiện'}</strong><p>{x.repairDetails || 'Kỹ thuật viên đã tiếp nhận yêu cầu.'}</p><small>Kỹ thuật viên #{x.performedByUserId} · Chi phí: {money(x.repairCost)}{x.completedDate && ` · ${date(x.completedDate)}`}</small></div>)}</article>)}</div>}
    </>}</div>
  </Modal>{assignees&&<Assignees id={id} onClose={()=>setAssignees(false)} canEdit={canAssign&&e?.status!=='DA_THANH_LY'}/>}</>;
}
