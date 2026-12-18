import {useState} from 'react';
import {api,query} from '../../lib/api';
import {ErrorNotice,Modal} from '../../components/UI';
import type {Catalogs,Equipment,Named,Page} from '../../lib/types';
import type {Preview,ReferenceData} from './equipmentWorkbook';

type Props={
  filters:Record<string,string>;total?:number;catalogs?:Catalogs;departments:Named[];
  canImport:boolean;onSaved:(message:string)=>void;
};

async function allMatching(filters:Props['filters'],total:number) {
  const machines:Equipment[]=[];
  for(let page=0;machines.length<total;page++){
    const result=await api<Page<Equipment>>('/equipments'+query({...filters,page,size:100}));
    if(result.totalItems!==total||!result.items.length)throw new Error('Danh sách đã thay đổi. Hãy tải lại trước khi xuất.');
    machines.push(...result.items);
  }
  if(new Set(machines.map(m=>m.id)).size!==total)throw new Error('Danh sách vừa thay đổi. Hãy xuất lại.');
  return machines;
}

function download(buffer:ArrayBuffer,name:string) {
  const blob=new Blob([buffer],{type:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'});
  const link=document.createElement('a');
  link.href=URL.createObjectURL(blob);
  link.download=name+'.xlsx';
  link.click();
  setTimeout(()=>URL.revokeObjectURL(link.href),30000);
}

function processWorkbook<T>(refs:ReferenceData, payload:{buffer?:ArrayBuffer;records?:Equipment[]}) {
  const worker=new Worker(new URL('./excelReader.worker.ts',import.meta.url),{type:'module'});
  let timer:number|undefined;
  return new Promise<T>((resolve,reject)=>{
    timer=window.setTimeout(()=>reject(new Error('Xử lý quá lâu. Hãy thử lại với tệp nhỏ hơn.')),60000);
    worker.onmessage=({data})=>data.error?reject(new Error(data.error)):resolve(data.result);
    worker.onerror=()=>reject(new Error('Không xử lý được Excel. Hãy thử lại với tệp mẫu.'));
    worker.postMessage({refs,...payload},payload.buffer?[payload.buffer]:[]);
  }).finally(()=>{window.clearTimeout(timer);worker.terminate();});
}

async function readFile(file:File,refs:ReferenceData) {
  if(!/\.xlsx$/i.test(file.name)||!file.size||file.size>5*1024*1024)
    throw new Error('Chọn tệp Excel .xlsx có dữ liệu, tối đa 5 MB.');
  return processWorkbook<Preview>(refs,{buffer:await file.arrayBuffer()});
}

export function ExcelActions({filters,total,catalogs,departments,canImport,onSaved}:Props) {
  const [open,setOpen]=useState(false);
  const [busy,setBusy]=useState('');
  const [error,setError]=useState<unknown>();
  const [preview,setPreview]=useState<Preview>();
  const [fileName,setFileName]=useState('');
  const refs=async():Promise<ReferenceData>=>({
    ...(catalogs??await api<Catalogs>('/catalogs')),departments
  });
  async function run(label:string,task:()=>Promise<void>){
    if(busy)return;
    setBusy(label);setError(undefined);
    try {await task();}catch(err){setError(err);}finally{setBusy('');}
  }
  function reset(){
    setError(undefined);setPreview(undefined);setFileName('');setOpen(false);
  }
  async function write(template:boolean){
    const records=template?undefined:await allMatching(filters,total!);
    const buffer=await processWorkbook<ArrayBuffer>(await refs(),{records});
    download(buffer,template?'Mau-nhap-thiet-bi':filters.archived==='true'?'Thiet-bi-da-xoa':'Danh-sach-thiet-bi');
  }
  async function save(){
    if(!preview || preview.errors.length || !preview.rows.length)return;
    const response=await api<{created:number}>('/equipments/import',{
      method:'POST',body:{rows:preview.rows.map(item=>item.data)}
    });
    reset();
    onSaved('Đã nhập '+response.created+' máy. Hồ sơ mới đang chờ nghiệm thu.');
  }
  return <>
    {canImport && <button className="button secondary" disabled={!catalogs||!!busy} onClick={()=>{reset();setOpen(true);}}>Nhập Excel</button>}
    <button className="button secondary" disabled={!total||!!busy} title="Xuất tất cả máy theo bộ lọc hiện tại"
      onClick={()=>run('Đang xuất…',()=>write(false))}>{!open&&busy?busy:'Xuất Excel'}</button>
    {!open && <ErrorNotice error={error}/>}
    {open && <Modal wide title="Nhập thiết bị từ Excel" subtitle="Chỉ thêm máy mới · Tệp .xlsx tối đa 5 MB và 500 máy" onClose={()=>{if(!busy)reset();}}>
      <div className="modal-body">
        <p>Điền mã, tên thiết bị, khoa/phòng và loại thiết bị ở trang <strong>Thiết bị</strong>. Chọn từ danh sách hoặc điền mã hay tên trong trang <strong>Danh mục</strong>.</p>
        <p className="form-hint">Mỗi máy cần một mã riêng, kể cả với máy đã xóa. Máy mới luôn chờ nghiệm thu. Cột trạng thái và thông tin xóa trong tệp xuất chỉ dùng để xem.</p>
        <div className="excel-controls">
          <button className="button secondary compact" disabled={!!busy} onClick={()=>run('Đang tạo mẫu…',()=>write(true))}>Tải tệp mẫu</button>
          <label className="button secondary compact">Chọn tệp Excel<input className="excel-input" aria-label="Chọn tệp Excel" type="file" accept=".xlsx" disabled={!!busy} onChange={e=>{
            const file=e.target.files?.[0];e.target.value='';
            if(!file)return;
            setPreview(undefined);setFileName(file.name);
            void run('Đang kiểm tra…',async()=>setPreview(await readFile(file,await refs())));
          }}/></label>
        </div>
        {fileName && <p>{fileName}</p>}
        {busy && <p role="status">{busy}</p>}
        <ErrorNotice error={error}/>
        {preview && <>
          {preview.errors.length>0 && <div role="alert"><strong>Hãy sửa tệp và chọn lại. Chưa lưu máy nào.</strong>
            <ul className="excel-errors">{preview.errors.map((item,i)=><li key={i}>{item}</li>)}</ul></div>}
          {preview.rows.length>0 && <><p className="excel-summary">Xem trước {preview.rows.length} máy</p>
            <div className="excel-preview"><table><thead><tr><th>Dòng</th><th>Mã</th><th>Tên thiết bị</th><th>Khoa/phòng</th><th>Loại</th></tr></thead>
              <tbody>{preview.rows.map(row=><tr key={row.line}><td>{row.line}</td><td>{row.data.code}</td><td>{row.data.title}</td><td>{row.department}</td><td>{row.device}</td></tr>)}</tbody>
            </table></div></>}
        </>}
      </div>
      <div className="modal-actions">
        <button className="button secondary" disabled={!!busy} onClick={reset}>Hủy</button>
        <button className="button primary" disabled={!!busy||!preview?.rows.length||!!preview.errors.length} onClick={()=>run('Đang lưu…',save)}>Xác nhận nhập</button>
      </div>
    </Modal>}
  </>;
}
