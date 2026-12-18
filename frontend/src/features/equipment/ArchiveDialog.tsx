import { useState, type FormEvent } from 'react';
import { Modal, ErrorNotice } from '../../components/UI';
import { api } from '../../lib/api';
import type { Equipment } from '../../lib/types';

export function ArchiveDialog({equipment, onClose, onSaved}: {
  equipment: Equipment; onClose:()=>void; onSaved:(message:string)=>void;
}) {
  const [reason,setReason]=useState('');
  const [error,setError]=useState<unknown>();
  const [busy,setBusy]=useState(false);
  const restore=!!equipment.archivedAt;
  async function submit(event:FormEvent) {
    event.preventDefault();
    if(busy || (!restore && !reason.trim())) return;
    setBusy(true);
    try {
      await api('/equipments/'+equipment.id+(restore?'/restore':'/archive'), {
        method:'POST',body:{version:equipment.version,reason:restore?undefined:reason.trim()}
      });
      onSaved(restore?'Đã khôi phục '+equipment.code+'. Kiểm tra lại phân công vận hành.':'Đã chuyển '+equipment.code+' vào mục Đã xóa.');
    } catch(err) {setError(err);setBusy(false);}
  }
  return <Modal title={restore?'Khôi phục thiết bị':'Xóa thiết bị'} subtitle={equipment.code+' · '+equipment.title} onClose={()=>{if(!busy)onClose();}}>
    <form onSubmit={submit}>
      <div className="modal-body">
        <ErrorNotice error={error}/>
        {restore ? <p>Máy sẽ trở lại danh sách theo dõi với trạng thái cũ. Bạn cần phân công lại người phụ trách nếu cần.</p> :
          <><p>Chỉ xác nhận nếu máy đã ngừng sử dụng. Máy sẽ được ẩn khỏi danh sách theo dõi và kết thúc phân công hiện tại. Bạn vẫn có thể xem lịch sử và khôi phục trong mục Đã xóa.</p>
          <label className="archive-reason">Lý do xóa *<textarea required maxLength={255} rows={3} value={reason} onChange={e=>setReason(e.target.value)} placeholder="Ví dụ: Máy đã ngừng sử dụng tại khoa"/></label></>}
      </div>
      <div className="modal-actions"><button className="button secondary" type="button" onClick={onClose} disabled={busy}>Hủy</button>
        <button className={'button '+(restore?'primary':'archive-submit')} disabled={busy||(!restore&&!reason.trim())}>{restore?'Xác nhận khôi phục':'Xác nhận xóa'}</button>
      </div>
    </form>
  </Modal>;
}
