import { useEffect, useState, type FormEvent } from 'react';
import { api } from '../../lib/api';
import { date, vietnamToday } from '../../lib/format';
import type { Equipment, User } from '../../lib/types';
import { ErrorNotice, Loading } from '../../components/UI';

type Details = {
  stage?: string; registeredBy?: number; creator?: string; reviewNote?: string; reference?: string;
  reviewer?: string; reviewedAt?: string; receiver?: string; receivedAt?: string; receiptNote?: string;
  inspectionRequired?: boolean; inspectionId?: number; member: boolean;
  usage: {usedOn:string;usedHours:number;plannedHours:number}[];
};
export const stages:Record<string,string> = {
  CHO_NGHIEM_THU:'Chờ nghiệm thu', CAN_BO_SUNG:'Cần bổ sung hồ sơ',
  CHO_BAN_GIAO:'Chờ khoa nhận máy', DA_NHAN:'Đã bàn giao'
};

export function Lifecycle({equipment:e,user,onSaved}:{equipment:Equipment;user:User;onSaved:(msg:string)=>void}) {
  const [data,setData]=useState<Details>();
  const [error,setError]=useState<unknown>();
  const [busy,setBusy]=useState(false);
  const [review,setReview]=useState('accept');
  const path='/equipments/'+e.id;
  useEffect(()=>{
    let active=true;
    api<Details>(path+'/lifecycle').then(v=>{if(active)setData(v);}).catch(err=>{if(active)setError(err);});
    return ()=>{active=false;};
  },[path]);
  if(!data) return error ? <ErrorNotice error={error}/> : <Loading/>;
  const canManage=user.permissions.includes('ASSET_MANAGE');
  const canReceive=data.member && user.permissions.includes('ASSET_RECEIVE');
  const reviewable=!e.archivedAt && (data.stage==='CHO_NGHIEM_THU'||data.stage==='CAN_BO_SUNG');
  const receiving=!e.archivedAt && data.stage==='CHO_BAN_GIAO';
  const available=!e.archivedAt && e.status==='DANG_SU_DUNG';
  async function submit(event:FormEvent<HTMLFormElement>,action:string) {
    event.preventDefault();
    const form=new FormData(event.currentTarget);
    const body:Record<string,unknown>={version:e.version,...Object.fromEntries(form.entries())};
    if(action==='usage'){
      body.usedHours=Number(body.usedHours); body.plannedHours=Number(body.plannedHours);
    } else if(action==='accept'){
      body.documentsChecked=form.has('documentsChecked');
      body.trialPassed=form.has('trialPassed');
      body.inspectionRequired=body.inspectionRequired==='yes';
    }
    setBusy(true);setError(undefined);
    try{
      await api(path+(action==='usage'?'/usage':'/commissioning/'+action),{method:'POST',body});
      onSaved(({accept:'Nghiệm thu đạt. Chờ khoa xác nhận nhận máy.',return:'Đã trả hồ sơ để bổ sung.',receive:'Khoa đã nhận máy.',usage:'Đã ghi nhật ký sử dụng.'} as Record<string,string>)[action]);
    }catch(err){setError(err);}finally{setBusy(false);}
  }
  return <>
    {data.stage && <section className="life-box">
      <h3>{stages[data.stage]}</h3>
      <p>Người lập · {data.creator}</p>
      {data.reference && <p>Biên bản {data.reference} · {data.reviewer} · {date(data.reviewedAt)}<br/>{data.reviewNote}</p>}
      {data.inspectionId && <p>Đối chiếu kết quả kiểm định #{data.inspectionId}</p>}
      {data.receiver && <p>Người nhận · {data.receiver} · {date(data.receivedAt)}<br/>{data.receiptNote}</p>}
      {e.status!=='DA_THANH_LY' && reviewable && (canManage && data.registeredBy!==user.id ?
        <form onSubmit={ev=>submit(ev,review)}>
          <div className="form-grid">
            <label>Kết luận nghiệm thu<select value={review} onChange={ev=>setReview(ev.target.value)}>
              <option value="accept">Đạt, chuyển bàn giao</option><option value="return">Trả lại để bổ sung</option>
            </select></label>
            <label>Số biên bản<input name="reference" required maxLength={120}/></label>
          </div>
          {review==='accept' && <>
            <label>Yêu cầu kiểm định<select name="inspectionRequired" required defaultValue="">
              <option value="">Chọn theo hồ sơ thiết bị</option>
              <option value="yes">Cần kiểm định đạt còn hiệu lực</option>
              <option value="no">Không yêu cầu theo hồ sơ</option>
            </select></label>
            <label className="check-line"><input type="checkbox" name="documentsChecked" required/>Đã kiểm tra hồ sơ, số máy và tài liệu kỹ thuật</label>
            <label className="check-line"><input type="checkbox" name="trialPassed" required/>Đã lắp đặt và chạy thử đạt</label>
          </>}
          <label>Nhận xét nghiệm thu<textarea name="note" required maxLength={350}/></label>
          <button className="button primary" disabled={busy}>Lưu nghiệm thu</button>
        </form> : <p>Cần người có quyền quản lý tài sản khác người lập để nghiệm thu.</p>)}
      {receiving && (canReceive ? <form onSubmit={ev=>submit(ev,'receive')}>
        <label>Ghi nhận bàn giao và hướng dẫn sử dụng<textarea name="note" required maxLength={350}/></label>
        <button className="button primary" disabled={busy}>Xác nhận nhận máy</button>
      </form> : <p>Nhân viên thuộc {e.departmentName} có quyền nhận máy sẽ xác nhận tại đây.</p>)}
    </section>}
    {(data.usage.length>0 || (available && (canManage || canReceive))) && <details className="life-box">
      <summary>Nhật ký sử dụng</summary>
      {available && (canManage || canReceive) && <form onSubmit={ev=>submit(ev,'usage')}>
        <p>Mỗi ngày ghi một lần cho máy này. Nhập tổng số giờ của cả ngày.</p>
        <label>Ngày sử dụng<input name="usedOn" type="date" required defaultValue={vietnamToday()} max={vietnamToday()}/></label>
        <div className="form-grid">
          <label>Giờ dự kiến<input name="plannedHours" type="number" required min="0.01" max="24" step="0.01"/></label>
          <label>Giờ thực tế<input name="usedHours" type="number" required min="0" max="24" step="0.01"/></label>
        </div>
        <button className="button primary" disabled={busy}>Ghi nhật ký</button>
      </form>}
      {data.usage.map(r=><p key={r.usedOn}>{date(r.usedOn)} · {r.usedHours} / {r.plannedHours} giờ dự kiến</p>)}
    </details>}
    <ErrorNotice error={error}/>
  </>;
}
