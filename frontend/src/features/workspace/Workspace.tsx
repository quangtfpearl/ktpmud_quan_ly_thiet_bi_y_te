import { useEffect, useRef, useState, type FormEvent } from 'react';
import { api, query } from '../../lib/api';
import type { Page, User } from '../../lib/types';
import { Empty, ErrorNotice, Icon, Loading, Modal, Pagination } from '../../components/UI';
import { date, money, vietnamToday as today } from '../../lib/format';
import { accounts, allocationFields, assets, care, catalogs, departments, equipmentStates, executionFields, labels, receiptFields, roles, sessions, stock, supplyCatalog, type Column, type Field, type Resource, type Row } from './schema';

type Options = Record<string, Row[]>;
type Command = { title:string; path:string; method?:string; fields:Field[]; initial?:Row; equipmentVersion?:boolean };
const has=(u:User,p?:string)=>!!p&&u.permissions.includes(p);
function useOptions(enabled=true){
 const [options,set]=useState<Options>({}),[error,setError]=useState<unknown>();
 useEffect(()=>{if(!enabled){set({departments:[]});return;}let live=true;Promise.all([api<Row[]>('/departments'),api<Row>('/catalogs')]).then(([departments,c])=>{if(live)set({...c,departments});}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[enabled]);
 return {options,error};
}
export function EntitySelect({field,value,onChange,disabled=false}:{field:Field;value:unknown;onChange:(v:unknown,row?:Row)=>void;disabled?:boolean}){
 const [term,setTerm]=useState(''),[options,setOptions]=useState<Row[]>([]),[error,setError]=useState<unknown>();
 useEffect(()=>{let live=true;const timer=window.setTimeout(()=>{const eq=field.type==='equipment';api<Page<Row>>((eq?'/equipments':'/administration/people')+query({q:term,size:50})).then(async page=>{
   const rows=page.items;if(eq&&value&&!rows.some(r=>r.id===Number(value))){const selected=await api<Row>(`/equipments/${value}`);rows.unshift(selected);}if(live){setOptions(rows);setError(undefined);}
  }).catch(e=>{if(live)setError(e);});},250);return()=>{live=false;window.clearTimeout(timer);};},[term,field.type,value]);
 return <div className="entity-select"><label>{field.label}{field.required?' *':''}<input aria-label={`Tìm ${field.label.toLowerCase()}`} value={term} onChange={e=>setTerm(e.target.value)} placeholder="Nhập tên hoặc mã để tìm…" disabled={disabled}/><select aria-label={field.label} required={field.required} disabled={disabled} value={String(value??'')} onChange={e=>{const v=e.target.value;onChange(v?Number(v):null,options.find(r=>r.id===Number(v)));}}><option value="">Chọn {field.label.toLowerCase()}</option>{options.map(r=><option key={r.id} value={r.id}>{r.code?`${r.code} · `:''}{r.title||r.displayName||r.name}</option>)}</select></label><ErrorNotice error={error}/><small>Tìm kiếm trong dữ liệu được cấp quyền, hiển thị tối đa 50 kết quả.</small></div>;
}
export function CommandForm({command,onClose,onSaved,onAddSupply}:{command:Command;onClose:()=>void;onSaved:()=>void;onAddSupply?:()=>void}){
 const {options:base,error:optionError}=useOptions(command.fields.some(f=>f.source&&f.source!=='roles'&&f.source!=='permissions'));const [extra,setExtra]=useState<Options>({});
 const [values,setValues]=useState<Row>(()=>({...Object.fromEntries(command.fields.map(f=>[f.key,f.type==='date'&&f.key!=='expiryDate'?today():f.type==='boolean'?true:f.multiple?[]:''])),...command.initial}));
 const [busy,setBusy]=useState(false),[error,setError]=useState<unknown>();
 const previous=useRef<{signature:string;key:string}|undefined>(undefined);
 const special=[...new Set(command.fields.map(f=>f.source).filter(s=>s==='roles'||s==='permissions'))].join(',');
 useEffect(()=>{let live=true;if(special)Promise.all(special.split(',').map(async s=>[s,await api<Row[]>(`/administration/${s}`)] as const)).then(p=>{if(live)setExtra(Object.fromEntries(p));}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[special]);
 const options={...base,...extra};const change=(key:string,v:unknown,row?:Row)=>setValues(old=>({...old,[key]:v,...(key==='equipmentId'?{equipmentVersion:row?.version}:{} )}));
 async function submit(e:FormEvent){e.preventDefault();setError(undefined);setBusy(true);
  try{
   const body:Row={};for(const f of command.fields){let v=values[f.key];if(f.multiple)v=(v||[]);else if(f.type==='boolean')v=v===true||v==='true';else if(f.type==='number'||f.type==='money'||f.type==='select'&&f.source&&!f.nameValue||f.type==='equipment'||f.type==='people')v=v==null||v===''?null:Number(v);else v=v==null||v===''?null:v;body[f.key]=v;}
   if(command.initial?.version!==undefined)body.version=command.initial.version;
   if(command.equipmentVersion){if(values.equipmentVersion==null)throw new Error('Cần chọn lại thiết bị để lấy phiên bản hồ sơ.');body.equipmentVersion=values.equipmentVersion;}
   if(command.path==='/stock/receipt'||command.path==='/stock/allocate'){
    const signature=JSON.stringify(body);if(previous.current?.signature!==signature)previous.current={signature,key:crypto.randomUUID()};body.requestKey=previous.current!.key;
   }
   await api(command.path,{method:command.method||'POST',body});onSaved();
  }catch(e){setError(e);setBusy(false);}
 }
 const waiting=!!optionError||!base.departments||!!special.split(',').filter(Boolean).find(s=>!extra[s]);
 const missingSupplies = !waiting
   && command.fields.some(field => field.source === 'supplyCategories')
   && !options.supplyCategories?.length;
 if (missingSupplies) {
   return <Modal title={command.title} onClose={onClose} wide>
     <div className="modal-body">
       <Empty title="Chưa có vật tư trong danh mục" detail={onAddSupply
         ? 'Thêm mã và tên vật tư, sau đó nhập kho trước khi cấp phát.'
         : 'Liên hệ người quản lý danh mục để thêm vật tư cần dùng.'}/>
     </div>
     <div className="modal-actions">
       <button type="button" className="button secondary" onClick={onClose}>Hủy</button>
       {onAddSupply && <button type="button" className="button primary" onClick={onAddSupply}>Thêm vật tư</button>}
     </div>
   </Modal>;
 }
 return <Modal title={command.title} subtitle="Các trường có dấu * là bắt buộc." onClose={()=>{if(!busy)onClose();}} wide><form onSubmit={submit}><div className="modal-body"><ErrorNotice error={error||optionError}/>{waiting&&!optionError&&<Loading/>}<fieldset disabled={busy||waiting} className="command-fields"><div className="form-grid">{command.fields.map(f=>{
   const value=values[f.key]??'',readOnly=!!command.initial?.id&&(f.key==='equipmentId'||command.path.startsWith('/administration/roles/')&&f.key==='name');
   if(f.type==='equipment'||f.type==='people')return <EntitySelect key={f.key} field={f} value={value} disabled={readOnly} onChange={(v,r)=>change(f.key,v,r)}/>;
   if(f.type==='boolean')return <label key={f.key}>{f.label}{f.required?' *':''}<select value={String(value)} onChange={e=>change(f.key,e.target.value==='true')}><option value="true">Có</option><option value="false">Không</option></select></label>;
   if(f.type==='select'){
    const pairs=f.options||(options[f.source||'']||[]).filter(r=>f.source!=='permissions'||!['USER_MANAGE','ASSET_DECIDE'].includes(r.name)).map(r=>[String(f.nameValue?r.name:r.id),`${r.code?`${r.code} · `:''}${labels[r.name]||r.name}`] as [string,string]);
    return <label key={f.key}>{f.label}{f.required?' *':''}<select multiple={f.multiple} required={f.required} size={f.multiple?Math.min(8,Math.max(3,pairs.length)):undefined} value={f.multiple?(value as unknown[]).map(String):String(value)} onChange={e=>change(f.key,f.multiple?Array.from(e.target.selectedOptions).map(o=>f.nameValue?o.value:Number(o.value)):e.target.value)}>{!f.multiple&&<option value="">Chọn…</option>}{pairs.map(([v,label])=><option value={v} key={v}>{label}</option>)}</select>{f.multiple&&<small>{f.source==='roles'?'Quản trị hệ thống và Ban giám đốc phải dùng tài khoản riêng.':'Giữ Ctrl để chọn nhiều mục.'}</small>}</label>;
   }
   if(f.type==='textarea')return <label key={f.key} className="span-2">{f.label}{f.required?' *':''}<textarea required={f.required} maxLength={f.max||500} value={value} onChange={e=>change(f.key,e.target.value)} rows={3}/></label>;
   return <label key={f.key}>{f.label}{f.required?' *':''}<input type={f.type==='money'?'number':f.type||'text'} required={f.required} readOnly={readOnly} minLength={f.type==='password'?f.min:undefined} min={f.type==='money'?0:f.min} max={f.type==='money'?9999999999999.99:f.type==='number'?f.max:undefined} maxLength={f.type!=='number'?f.max||255:undefined} step={f.type==='money'?'0.01':f.type==='number'?'1':undefined} value={value} autoComplete={f.type==='password'?'new-password':undefined} onChange={e=>change(f.key,e.target.value)}/></label>;
  })}</div></fieldset></div><div className="modal-actions"><button type="button" className="button secondary" disabled={busy} onClick={onClose}>Hủy</button><button className="button primary" disabled={busy||waiting}>{busy?'Đang lưu…':'Xác nhận'}</button></div></form></Modal>;
}
function valueText(value:unknown,key:string,options:Options):string{
 if(key==='expiryDate' && typeof value==='string') return value.split('-').reverse().join('/');
 if(value===null||value===undefined||value==='')return '—';
 if(typeof value==='boolean')return value?'Có':'Không';
 if(Array.isArray(value))return value.map(v=>typeof v==='object'?(labels[v.name]||v.name):labels[v]||v).join(', ');
 const refs:Record<string,string>={deviceId:'deviceTypes',departmentId:'departments',parentDepartmentId:'departments',fromDepartmentId:'departments',toDepartmentId:'departments',actualDepartmentId:'departments',expectedDepartmentId:'departments',categoryId:'categories',unitId:'units',providerId:'providers',projectId:'projects',supplyCategoryId:'supplyCategories'};
 if(refs[key])return options[refs[key]]?.find(r=>r.id===Number(value))?.name||`#${value}`;
 if(/Cost$|Amount$|Price$|Value$/.test(key))return money(Number(value));
 if(/Date$|At$|^startDate$|^endDate$/.test(key))return date(String(value));
 return labels[String(value)]||String(value);
}
function Table({rows,columns,options,actions}:{rows:Row[];columns:Column[];options:Options;actions?:(row:Row)=>React.ReactNode}){
 return <div className="table-scroll workspace-table"><table><thead><tr>{columns.map(([k,l])=><th key={k}>{l}</th>)}{actions&&<th>Thao tác</th>}</tr></thead><tbody>{rows.map((row,i)=><tr key={row.timing ? row.kind+'-'+row.id : row.id??i}>{columns.map(([k])=><td key={k}>{k==='timing'?<span className={'badge status-'+row[k]}>{labels[row[k]]}</span>:valueText(row[k],k,options)}</td>)}{actions&&<td><div className="workspace-actions">{actions(row)}</div></td>}</tr>)}</tbody></table></div>;
}
function Inventory({row,onClose,onChanged}:{row:Row;onClose:()=>void;onChanged:()=>void}){
 const [resolution,setResolution]=useState<Row>();
 const {options}=useOptions();const [page,setPage]=useState(0),[revision,refresh]=useState(0),[data,set]=useState<Page<Row>>(),[error,setError]=useState<unknown>(),[item,setItem]=useState<Row>();
 useEffect(()=>{let live=true;set(undefined);api<Page<Row>>(`/assets/inventories/${row.id}/items`+query({page,size:20})).then(r=>{if(live){set(r);setError(undefined);}}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[row.id,page,revision]);
 return <><Modal title={row.title} subtitle="Đối chiếu từng thiết bị. Kết quả không tự ghi đè hồ sơ tài sản." onClose={onClose} wide><div className="modal-body"><ErrorNotice error={error}/>{!data&&!error?<Loading/>:data&&<><Table rows={data.items} options={options} columns={[["equipmentCode","Thiết bị"],["expectedDepartmentName","Khoa trên sổ"],["expectedStatus","Trạng thái trên sổ"],["present","Tìm thấy"],["actualDepartmentName","Khoa thực tế"],["actualStatus","Thực tế"],["notes","Ghi nhận"],["discrepancy","Chênh lệch"],["outcome","Kết luận"],["reference","Chứng từ"],["resolutionNote","Nội dung xử lý"],["resolver","Người xử lý"],["resolvedAt","Thời điểm"]]} actions={r=>row.status==='DANG_KIEM_KE'?<button className="text-button" onClick={()=>setItem(r)}>Ghi nhận</button>:r.discrepancy&&!r.outcome&&<button className="text-button" onClick={()=>setResolution(r)}>Xử lý chênh lệch</button>}/><Pagination page={page} pages={data.totalPages} total={data.totalItems} onPage={setPage}/></>}</div></Modal>
 {resolution&&<CommandForm command={{
   title:'Kết luận chênh lệch · '+resolution.equipmentCode,
   path:'/assets/inventories/'+row.id+'/items/'+resolution.id+'/resolve',initial:{version:resolution.version},
   fields:[{key:'outcome',label:'Kết quả đã xác minh',type:'select',required:true,options:[
     ['DA_DOI_CHIEU','Đã đối chiếu lại'],['DA_BAO_HONG','Đã báo hỏng'],['DA_DIEU_CHUYEN','Đã điều chuyển'],['DA_LAP_BIEN_BAN','Đã lập biên bản']]},
     {key:'reference',label:'Số phiếu hoặc biên bản',required:true,max:120},
     {key:'note',label:'Kết luận cuối cùng (không tự đổi hồ sơ thiết bị)',type:'textarea',required:true}]
 }} onClose={()=>setResolution(undefined)} onSaved={()=>{setResolution(undefined);refresh(n=>n+1);onChanged();}}/>}
 {item&&<CommandForm command={{title:`Kiểm kê ${item.equipmentCode}`,path:`/assets/inventories/${row.id}/items/${item.id}`,method:'PUT',initial:{...item,present:item.present??true},fields:[{key:'present',label:'Tìm thấy thiết bị',type:'boolean',required:true},{key:'actualDepartmentId',label:'Khoa thực tế (bắt buộc nếu tìm thấy)',type:'select',source:'departments'},{key:'actualStatus',label:'Trạng thái thực tế (nếu tìm thấy)',type:'select',options:equipmentStates},{key:'notes',label:'Ghi nhận / lý do không tìm thấy',type:'textarea',max:500}]}} onClose={()=>setItem(undefined)} onSaved={()=>{setItem(undefined);refresh(n=>n+1);onChanged();}}/>}</>;
}
function Members({row,onClose,onChanged}:{row:Row;onClose:()=>void;onChanged:()=>void}){
 const {options}=useOptions();const [rows,set]=useState<Row[]>(),[error,setError]=useState<unknown>(),[command,setCommand]=useState<Command>(),[revision,refresh]=useState(0);
 useEffect(()=>{let live=true;api<Row[]>(`/departments/${row.id}/members`).then(r=>{if(live)set(r);}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[row.id,revision]);
 return <><Modal title={`Nhân sự: ${row.name}`} onClose={onClose} wide><div className="modal-body"><ErrorNotice error={error}/><button className="button secondary" onClick={()=>setCommand({title:'Phân công nhân sự',path:`/departments/${row.id}/members`,fields:[{key:'userId',label:'Nhân sự',type:'people',required:true},{key:'startedOn',label:'Bắt đầu công tác',type:'date',required:true}]})}>Thêm phân công</button>{!rows?<Loading/>:<Table rows={rows} options={options} columns={[["displayName","Nhân sự"],["startedOn","Bắt đầu"],["endedOn","Kết thúc"]]} actions={r=>!r.endedOn&&<button className="text-button" onClick={()=>setCommand({title:'Kết thúc phân công',path:`/departments/${row.id}/members/${r.id}/end`,method:'PUT',fields:[{key:'endedOn',label:'Ngày cuối công tác (vẫn có quyền trong ngày này)',type:'date',required:true}]})}>Kết thúc</button>}/>}</div></Modal>{command&&<CommandForm command={command} onClose={()=>setCommand(undefined)} onSaved={()=>{setCommand(undefined);refresh(n=>n+1);onChanged();}}/>}</>;
}
function Detail({resource,row,options,onClose}:{resource:Resource;row:Row;options:Options;onClose:()=>void}){
 const [events,setEvents]=useState<Row[]>(),[error,setError]=useState<unknown>();
 useEffect(()=>{let live=true;if(resource.path.startsWith('/assets/'))api<Row[]>(`${resource.path}/${row.id}/events`).then(r=>{if(live)setEvents(r);}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[resource.path,row.id]);
 const names=Object.fromEntries([...resource.columns,...(resource.fields||[]).map(f=>[f.key,f.label]),['recallReason','Lý do thu hồi'],['recallReference','Số thông báo'],['recalledAt','Thời điểm thu hồi'],['recalledByName','Người thu hồi'],['note','Ghi nhận'],['recorder','Người đối chiếu'],['recordedAt','Thời điểm đối chiếu'],['version','Phiên bản'],['appraisalNote','Ý kiến thẩm định'],['appraiserName','Người thẩm định'],['appraisedAt','Thời điểm thẩm định'],['decisionNote','Nội dung quyết định'],['requestedByUserId','Người lập'],['decidedByUserId','Người duyệt'],['decidedAt','Thời điểm duyệt'],['reference','Chứng từ / lý do'],['performedByUserId','Người thực hiện'],['receiptActorId','Người ghi nhận bàn giao'],['receiptAt','Thời điểm giao nhận'],['receiptNote','Ghi nhận của khoa nhận'],['openedOn','Ngày phát hiện'],['resolutionNote','Nội dung đã khắc phục'],['resolvedAt','Thời điểm đóng'],['resolvedBy','Tài khoản đóng việc'],['verifiedLogId','Nhật ký bảo trì xác minh'],['verifiedInspectionId','Kiểm định xác minh'],['inspectionId','Kiểm định ban đầu'],['maintenanceLogId','Nhật ký bảo trì ban đầu']]);
 return <Modal title={`${resource.label} #${row.id}`} onClose={onClose} wide><div className="modal-body"><dl className="detail-grid">{Object.entries(row).filter(([k])=>names[k]).map(([k,v])=><div key={k}><dt>{names[k]}</dt><dd>{valueText(v,k,options)}</dd></div>)}</dl><ErrorNotice error={error}/>{events&&<><h3>Lịch sử xử lý</h3>{events.map(e=><p className="event-line" key={e.id}>{date(e.occurredAt)} · {e.actorName} · {labels[e.action]||({CREATED:'Lập phiếu',CLOSED:'Đóng kiểm kê',ITEM_CHECKED:'Ghi kết quả kiểm kê'} as Row)[e.action]||e.action}{e.detail&&` · ${e.detail}`}</p>)}</>}</div></Modal>;
}
export function ResourcePage({resource:s,user,notify}:{resource:Resource;user:User;notify:(s:string)=>void}){
 const {options,error:optionsError}=useOptions(user.permissions.includes('EQUIPMENT_READ'));const [page,setPage]=useState(0),[revision,refresh]=useState(0),[term,setTerm]=useState(''),[q,setQ]=useState(''),[equipment,setEquipment]=useState<unknown>('');
 const [kind,setKind]=useState(''), [period,setPeriod]=useState('all');
 const [data,setData]=useState<Page<Row>>(),[error,setError]=useState<unknown>(),[command,setCommand]=useState<Command>(),[detail,setDetail]=useState<Row>(),[inventory,setInventory]=useState<Row>(),[members,setMembers]=useState<Row>();
 useEffect(()=>{let live=true;setData(undefined);setError(undefined);api<Page<Row>|Row[]>(s.path+query({page,size:20,kind:kind||undefined,period:s.key==='due'?period:undefined,q:q||undefined,equipmentId:equipment?Number(equipment):undefined})).then(r=>{if(live)setData(Array.isArray(r)?{items:r,page:0,size:r.length,totalItems:r.length,totalPages:r.length?1:0}:r);}).catch(e=>{if(live)setError(e);});return()=>{live=false;};},[s.path,page,revision,q,equipment,kind,period]);
 const reload=()=>refresh(n=>n+1),saved=()=>{setCommand(undefined);reload();notify('Đã lưu dữ liệu.');};
 function create(resource = s){
   setCommand({
     title: `Thêm ${resource.label.toLowerCase()}`,
     path: resource.createPath || resource.path,
     fields: resource.fields || [],
     equipmentVersion: ['transfers', 'liquidations'].includes(resource.key),
   });
 }
 const isStockBalance = s.key === 'balances';
 const canAddSupply = isStockBalance && has(user, supplyCatalog.permission);
 const action=(r:Row)=>{
  const buttons=[<button className="text-button" key="detail" onClick={()=>setDetail(r)}>Chi tiết</button>];
  if(s.key==='corrective-actions' && has(user,'CARE_WRITE') && !['HOAN_THANH','DA_THANH_LY'].includes(r.status)){
   buttons.push(<button className="text-button" key="claim" onClick={()=>setCommand({title:'Nhận phụ trách khắc phục',path:`${s.path}/${r.id}/claim`,fields:[{key:'dueDate',label:'Hạn xử lý',type:'date',required:true}],initial:{version:r.version,dueDate:r.dueDate||today()}})}>{r.assigneeId===user.id?'Đổi hạn':'Nhận phụ trách'}</button>);
   if(r.assigneeId===user.id)buttons.push(<button className="text-button" key="resolve" onClick={()=>setCommand({title:'Đóng việc sau khi kiểm tra lại đạt',path:`${s.path}/${r.id}/resolve`,fields:[{key:'resolutionNote',label:'Nội dung khắc phục',type:'textarea',required:true,max:500}],initial:{version:r.version}})}>Đóng việc</button>);
  }
  if(s.editable&&has(user,s.permission)&&!(s.key==='roles'&&['ADMIN','DIRECTOR'].includes(r.name)))buttons.push(<button className="text-button" key="edit" onClick={()=>setCommand({title:`Sửa ${s.label.toLowerCase()}`,path:`${s.path}/${r.id}`,method:'PUT',fields:s.fields!,initial:{...r,...(r.permissions?{permissionIds:r.permissions.map((p:Row)=>p.id)}:{})}})}>Chỉnh sửa</button>);
  if(s.key==='maintenances'&&has(user,'CARE_WRITE'))buttons.push(<button className="text-button" key="log" onClick={()=>setCommand({title:'Ghi kết quả bảo trì',path:`${s.path}/${r.id}/logs`,fields:executionFields,initial:r})}>Ghi bảo trì</button>);
  if(s.path.startsWith('/assets/')&&['CHO_THAM_DINH','CHO_DUYET'].includes(r.status)){
   const initial=r.status==='CHO_THAM_DINH';
   const manager=user.roles.includes('EQUIPMENT_MANAGER')&&has(user,'ASSET_MANAGE');
   const decision=(initial||s.key==='transfers')?manager:has(user,'ASSET_DECIDE');
   const own=r.requestedByUserId===user.id;
   if(decision&&own)buttons.push(<small key="other">Chờ người khác xét duyệt</small>);
   if(decision&&!own&&r.appraisedByUserId!==user.id){
    for(const pass of [true,false]){
     const action=initial?(pass?'appraise':'decline'):(pass?'approve':'reject');
     const label=pass?(initial?'Thẩm định':'Duyệt'):'Từ chối';
     buttons.push(<button className="text-button" key={action} onClick={()=>setCommand({
      title:(initial&&pass?'Thẩm định và trình Ban giám đốc':label)+' · '+s.label+' #'+r.id,
      path:s.path+'/'+r.id+'/'+action,initial:r,
      fields:[{key:'note',label:!pass?'Lý do từ chối':initial?'Ý kiến thẩm định':'Nội dung quyết định',type:'textarea',max:500,required:initial||!pass}]
     })}>{label}</button>);
    }
   }
   if(own)buttons.push(<button className="text-button" key="cancel" onClick={()=>setCommand({title:'Hủy phiếu đang chờ',path:`${s.path}/${r.id}/cancel`,fields:[{key:'note',label:'Lý do hủy',type:'textarea',required:true,max:500}],initial:r})}>Hủy phiếu</button>);
  }
  if(s.key==='transfers' && r.status==='CHO_NHAN' && r.receivingMember && has(user,'ASSET_RECEIVE')){
   for(const [action,label] of [['receive','Xác nhận đã nhận máy'],['decline-receipt','Từ chối nhận']]){
    buttons.push(<button className="text-button" key={action} onClick={()=>setCommand({
     title:label,path:`${s.path}/${r.id}/${action}`,initial:r,
     fields:[{key:'note',label:action==='receive'?'Ghi nhận khi bàn giao':'Lý do từ chối nhận',type:'textarea',required:action==='decline-receipt',max:500}],
    })}>{label}</button>);
   }
  }
  if(s.key==='inventories'){
   buttons.push(<button className="text-button" key="items" onClick={()=>setInventory(r)}>Kết quả từng thiết bị</button>);
   if(r.status==='DANG_KIEM_KE')buttons.push(<button className="text-button" key="close" onClick={()=>setCommand({title:'Đóng đợt kiểm kê đã ghi đủ kết quả',path:`${s.path}/${r.id}/close`,fields:[],initial:r})}>Đóng đợt</button>);
  }
  if(s.key==='lots' && !r.recalledAt && has(user,'STOCK_MANAGE'))buttons.push(
    <button className="text-button danger-text" key="recall" onClick={()=>setCommand({
      title:'Khóa và thu hồi lô '+r.lotNumber+' · '+r.name,
      path:'/stock/lots/'+r.id+'/recall',
      fields:[{key:'reference',label:'Số thông báo thu hồi',max:120,required:true},
              {key:'reason',label:'Lý do thu hồi và cách ly toàn bộ số còn lại',type:'textarea',required:true}]
    })}>Thu hồi lô</button>);
  if(s.key==='lot-trace' && r.recalledAt && r.kind==='ALLOCATION' && !r.recordedAt && has(user,'STOCK_MANAGE'))buttons.push(
    <button className="text-button" key="reconcile" onClick={()=>setCommand({
      title:'Đối chiếu lô '+r.lotNumber+' · '+(r.departmentName||r.equipmentCode)+' · Đã cấp '+r.quantity,
      path:'/stock/lot-trace/'+r.id+'/reconcile',
      fields:[{key:'returned',label:'Số đã thu về để cách ly',type:'number',min:0,max:r.quantity,required:true},
              {key:'note',label:'Xác nhận cuối cùng và lý do nếu không thu đủ',type:'textarea',required:true}]
    })}>Đối chiếu thu hồi</button>);
  if(s.key==='balances'&&has(user,'STOCK_MANAGE'))buttons.push(<button className="text-button" key="threshold" onClick={()=>setCommand({title:'Đặt ngưỡng tồn tối thiểu',path:`/stock/balances/${r.supplyCategoryId}/threshold`,method:'PUT',fields:[{key:'minRequiredQuantity',label:'Tồn tối thiểu',type:'number',min:0,max:1000000000,required:true}],initial:r})}>Ngưỡng tồn</button>);
  if(s.key==='accounts'&&has(user,'USER_MANAGE')){
   buttons.push(<button className="text-button" key="active" onClick={()=>setCommand({title:r.isActive?'Khóa tài khoản và thu hồi các phiên':'Mở khóa tài khoản',path:`/users/${r.id}/active`,method:'PATCH',fields:[],initial:{...r}})}> {r.isActive?'Khóa':'Mở khóa'}</button>);
   if(user.roles.includes('ADMIN'))buttons.push(<button className="text-button" key="roles" onClick={()=>setCommand({title:'Gán vai trò tài khoản',path:`/administration/accounts/${r.id}/roles`,method:'PUT',fields:[{key:'roleIds',label:'Vai trò',type:'select',source:'roles',multiple:true,required:true}],initial:{...r,roleIds:r.roles.map((x:Row)=>x.id)}})}>Vai trò</button>);
  }
  if(s.key==='departments'&&has(user,'DEPARTMENT_MANAGE'))buttons.push(<button className="text-button" key="members" onClick={()=>setMembers(r)}>Nhân sự</button>);
  if(s.key==='providers'&&has(user,'CATALOG_MANAGE'))buttons.push(<button className="text-button" key="categories" onClick={async()=>{try{const selected=await api<Row[]>(`/administration/catalogs/providers/${r.id}/categories`);setCommand({title:'Nhóm thiết bị nhà cung cấp phục vụ',path:`/administration/catalogs/providers/${r.id}/categories`,method:'PUT',fields:[{key:'categoryIds',label:'Nhóm thiết bị',type:'select',source:'categories',multiple:true}],initial:{...r,categoryIds:selected.map(c=>c.id)}});}catch(e){setError(e);}}}>Lĩnh vực</button>);
  if(s.key==='sessions'&&r.isActive)buttons.push(<button className="text-button" key="revoke" onClick={()=>setCommand({title:r.currentSession?'Thu hồi phiên hiện tại và đăng xuất':'Thu hồi phiên truy cập',path:`/administration/sessions/${r.id}`,method:'DELETE',fields:[],initial:r})}>Thu hồi</button>);
  return buttons;
 };
 // Commands with no form fields still carry their explicit state change.
 const actualCommand=command&&command.path.endsWith('/active')?{...command,fields:[{key:'active',label:'Cho phép đăng nhập',type:'boolean' as const,required:true}],initial:{...command.initial,active:!command.initial?.isActive}}:command;
 return <><div className="page-title">
  <div><h1>{s.label}</h1><p>{s.key==='due'?'Theo dõi các mốc quá hạn, hôm nay và 30 ngày tới theo giờ Việt Nam.':s.key==='lots'?'Thu hồi sẽ khóa lô ngay. Vào Truy xuất lô để đối chiếu từng nơi đã nhận.':s.key==='lot-trace'?'Đối chiếu một lần khi có kết quả cuối cùng. Hàng thu về được cách ly, không cộng vào tồn có thể cấp.':isStockBalance?'Số dư tính từ nhập kho và cấp phát. Không sửa trực tiếp số dư.':'Dữ liệu và thao tác theo quyền của tài khoản.'}</p></div>
  <div className="workspace-actions">
    {s.fields&&has(user,s.permission)&&<button className="button primary" onClick={()=>create()}><Icon name="plus"/>Thêm mới</button>}
    {canAddSupply && <button className="button secondary" onClick={()=>create(supplyCatalog)}><Icon name="plus"/>Thêm vật tư</button>}
    {isStockBalance&&has(user,'STOCK_MANAGE')&&<>
      <button className="button primary" onClick={()=>setCommand({title:'Nhập kho vật tư',path:'/stock/receipt',fields:receiptFields})}>Nhập kho</button>
      <button className="button secondary" onClick={()=>setCommand({title:'Cấp phát vật tư',path:'/stock/allocate',fields:allocationFields})}>Cấp phát vật tư</button>
    </>}
  </div>
 </div>
  <section className="panel"><div className="panel-heading"><h2>Danh sách {data&&<span className="count">{data.totalItems}</span>}</h2><button className="button secondary compact" onClick={reload}>Tải lại</button></div>
   {s.key==='due' && <div className="filters schedule-filters">
    <label>Nghiệp vụ<select value={kind} onChange={e=>{setKind(e.target.value);setPage(0);}}>
      <option value="">Tất cả nghiệp vụ</option><option value="KIEM_DINH">Kiểm định</option>
      <option value="BAO_TRI">Bảo trì</option><option value="BAO_HANH">Bảo hành</option>
    </select></label>
    <label>Thời hạn<select value={period} onChange={e=>{setPeriod(e.target.value);setPage(0);}}>
      <option value="all">Tất cả các mốc</option><option value="overdue">Quá hạn</option>
      <option value="today">Hôm nay</option><option value="next7">7 ngày tới</option><option value="next30">30 ngày tới</option>
    </select></label>
   </div>}
   {s.search&&<form className="filters" onSubmit={e=>{e.preventDefault();setQ(term);setPage(0);}}><input aria-label="Tìm trong danh sách" placeholder={s.path.startsWith('/stock/')?'Tìm số lô, mã hoặc tên vật tư…':'Tìm theo mã hoặc tên…'} value={term} onChange={e=>setTerm(e.target.value)}/><button className="button secondary">Tìm</button></form>}
   {s.equipmentFilter&&<div className="workspace-equipment-filter"><EntitySelect field={{key:'equipmentId',label:'Lọc theo thiết bị',type:'equipment'}} value={equipment} onChange={v=>{setEquipment(v);setPage(0);}}/></div>}
   <div className="panel-notice"><ErrorNotice error={error||optionsError}/></div>{!data&&!error?<Loading/>:!data?.items.length?<Empty/>:<Table rows={data.items} columns={s.columns} options={options} actions={s.key==='due'?undefined:action}/>}
   {data&&!s.array&&<Pagination page={page} pages={data.totalPages} total={data.totalItems} onPage={setPage}/>}</section>
  {actualCommand&&<CommandForm key={actualCommand.path} command={actualCommand} onClose={()=>setCommand(undefined)} onAddSupply={canAddSupply ? ()=>create(supplyCatalog) : undefined} onSaved={()=>{if(s.key==='sessions'&&actualCommand.initial?.currentSession)window.dispatchEvent(new Event('session-expired'));saved();}}/>}
  {detail&&<Detail resource={s} row={detail} options={options} onClose={()=>setDetail(undefined)}/>}
  {inventory&&<Inventory row={inventory} onClose={()=>{setInventory(undefined);reload();}} onChanged={reload}/>}
  {members&&<Members row={members} onClose={()=>setMembers(undefined)} onChanged={reload}/>}
 </>;
}
function Profile({user,notify}:{user:User;notify:(s:string)=>void}){
 const [command,setCommand]=useState<Command>(),[error,setError]=useState<unknown>();
 async function edit(){try{const profile=await api<Row>('/administration/profile');setCommand({title:'Chỉnh sửa hồ sơ cá nhân',path:'/administration/profile',method:'PUT',initial:profile,fields:[{key:'displayName',label:'Họ tên',required:true},{key:'email',label:'Email',type:'email',required:true},{key:'phone',label:'Điện thoại',max:20},{key:'address',label:'Địa chỉ'}]});}catch(e){setError(e);}}
 return <><div className="profile-tools"><button className="button secondary" onClick={edit}>Hồ sơ cá nhân</button><button className="button secondary" onClick={()=>setCommand({title:'Đổi mật khẩu và thu hồi các phiên khác',path:'/administration/password',method:'PUT',fields:[{key:'currentPassword',label:'Mật khẩu hiện tại',type:'password',required:true,max:72},{key:'newPassword',label:'Mật khẩu mới',type:'password',min:12,max:72,required:true}]})}>Đổi mật khẩu</button></div><ErrorNotice error={error}/><ResourcePage resource={sessions} user={user} notify={notify}/>{command&&<CommandForm command={command} onClose={()=>setCommand(undefined)} onSaved={()=>{setCommand(undefined);notify('Đã cập nhật tài khoản.');window.dispatchEvent(new Event('profile-updated'));}}/>}</>;
}
export function Workspace({page,user,notify,initialTab}:{page:string;initialTab?:string;user:User;notify:(s:string)=>void}){
 const choices=page==='care'?care:page==='assets'?assets.filter(s=>s.key==='procurements'||(s.key==='liquidations'?(has(user,'ASSET_MANAGE')||has(user,'ASSET_DECIDE')):s.key==='inventories'?has(user,'ASSET_MANAGE'):!has(user,'ASSET_DECIDE'))):page==='catalogs'?catalogs:page==='stock'?stock:page==='departments'?[departments]:page==='accounts'?[accounts]:page==='roles'?[roles]:[];
 const [selected,setSelected]=useState(initialTab||choices[0]?.key);const resource=choices.find(s=>s.key===selected)||choices[0];
 if(page==='profile')return <Profile user={user} notify={notify}/>;
 if(!resource)return <Empty title="Không có dữ liệu phù hợp với quyền truy cập"/>;
 return <>{choices.length>1&&<nav className="module-tabs" aria-label="Chọn nghiệp vụ">{choices.map(s=><button key={s.key} className={`button ${resource.key===s.key?'primary':'secondary'}`} onClick={()=>{if(initialTab && s.key==='procurements')window.location.hash='/assets';setSelected(s.key);}}>{s.label}</button>)}</nav>}<ResourcePage key={resource.path} resource={resource} user={user} notify={notify}/></>;
}
