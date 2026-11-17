import { useEffect, useState } from 'react';
import { api } from '../../lib/api';
import { Empty, ErrorNotice, Loading, Modal } from '../../components/UI';
import { CommandForm } from '../workspace/Workspace';
type Person={id:number;displayName:string;relationType:string};
export function Assignees({id,onClose,canEdit=false}:{id:number;onClose:()=>void;canEdit?:boolean}){
 const [rows,setRows]=useState<Person[]>(),[error,setError]=useState<unknown>(),[adding,setAdding]=useState(false),[revision,refresh]=useState(0),[busy,setBusy]=useState(false);
 useEffect(()=>{let live=true;api<Person[]>(`/equipments/${id}/assignees`).then(r=>{if(live)setRows(r);}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[id,revision]);
 async function end(target:number){setBusy(true);setError(undefined);try{await api(`/equipments/${id}/assignees/${target}`,{method:'DELETE'});refresh(n=>n+1);}catch(e){setError(e);}finally{setBusy(false);}}
 return <><Modal title="Người phụ trách và vận hành" onClose={onClose}><div className="modal-body"><ErrorNotice error={error}/>{canEdit&&<button className="button primary" onClick={()=>setAdding(true)}>Phân công người phụ trách</button>}{!rows?<Loading/>:!rows.length?<Empty title="Chưa phân công" detail="Người được phân công sẽ xuất hiện tại đây."/>:rows.map(r=><div className="event-line" key={r.id}><strong>{r.displayName}</strong><p>{r.relationType==='NguoiPhuTrachChinh'?'Phụ trách chính':'Kỹ thuật viên vận hành'}</p>{canEdit&&<button className="text-button" disabled={busy} onClick={()=>end(r.id)}>Kết thúc phân công</button>}</div>)}</div></Modal>{adding&&<CommandForm command={{title:'Phân công thiết bị',path:`/equipments/${id}/assignees`,fields:[{key:'userId',label:'Người được phân công',type:'people',required:true},{key:'relationType',label:'Trách nhiệm',type:'select',required:true,options:[['NguoiPhuTrachChinh','Phụ trách chính'],['KTV_VanHanh','Kỹ thuật viên vận hành']]}]}} onClose={()=>setAdding(false)} onSaved={()=>{setAdding(false);refresh(n=>n+1);}}/>}</>;
}
