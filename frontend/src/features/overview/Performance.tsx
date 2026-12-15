import { useEffect, useState } from 'react';
import { ErrorNotice, Loading } from '../../components/UI';
import { api } from '../../lib/api';
import { money } from '../../lib/format';
import type { Named } from '../../lib/types';

type RecordRow = {
  departmentId:number|null;departmentName:string;code:string;title:string;
  cost:number|null;attempts:number|null;
};
type CostRow = {key:string;name:string;cost:number;attempts:number};

function group(rows:RecordRow[],ward:string){
  const groups=new Map<string,CostRow>();
  for(const row of rows){
    const id=String(row.departmentId);
    if(!row.attempts || (ward && ward!==id)) continue;
    const key=ward ? row.code : id;
    const name=ward ? row.code+' · '+row.title : row.departmentName;
    const value=groups.get(key)??{key,name,cost:0,attempts:0};
    value.cost+=row.cost??0;
    value.attempts+=row.attempts;
    groups.set(key,value);
  }
  return [...groups.values()].sort((a,b)=>b.cost-a.cost);
}

function CostBars({rows}:{rows:CostRow[]}){
  if(!rows.length) return <div className="metrics-empty">
    <strong>Chưa có chi phí sửa chữa trong kỳ</strong>
    <span>Chi phí xuất hiện khi kỹ thuật viên ghi kết quả sửa.</span>
  </div>;
  const max=Math.max(1,rows[0].cost);
  return <div className="metrics-bars">{rows.map(r=><div key={r.key}>
    <div className="eq-row-title">
      <span><strong>{r.name}</strong> <small>· {r.attempts} lần sửa</small></span>
      <b>{money(r.cost)}</b>
    </div>
    <span className="eq-track" aria-hidden="true"><span className="eq-suspended" style={{width:r.cost/max*100+'%'}}/></span>
  </div>)}</div>;
}

export function Performance({revision}:{revision:number}){
  const [days,setDays]=useState('30');
  const [ward,setWard]=useState('');
  const [data,setData]=useState<[RecordRow[],Named[]]>();
  const [error,setError]=useState<unknown>();
  useEffect(()=>{
    let live=true;
    setError(undefined);setData(undefined);
    Promise.all([api<RecordRow[]>('/equipments/performance?days='+days),api<Named[]>('/departments')])
      .then(result=>{if(live)setData(result);}).catch(err=>{if(live)setError(err);});
    return ()=>{live=false;};
  },[days,revision]);
  const rows=data?group(data[0],ward):[];
  return <section className="panel eq-charts" aria-label="Chi phí sửa chữa">
    <h2>Chi phí sửa chữa</h2>
    <div className="metrics-controls">
      <label className="eq-filter">Kỳ báo cáo<select value={days} onChange={e=>{setDays(e.target.value);setWard('');}}>
        {[7,30,90,365].map(d=><option value={d} key={d}>{d} ngày gần nhất</option>)}
      </select></label>
      <label className="eq-filter">Xem theo khoa<select value={ward} onChange={e=>setWard(e.target.value)}>
        <option value="">So sánh các khoa</option>
        {data?.[1].map(d=><option key={d.id} value={d.id}>{d.name}</option>)}
        {data?.[0].some(r=>r.departmentId==null)&&<option value="null">Chưa xác định khoa</option>}
      </select></label>
    </div>
    <p className="eq-note">{ward?'Chi phí từng máy trong khoa.':'Chọn khoa để xem từng máy.'} Chỉ tính các lần sửa đã ghi kết quả trong kỳ.</p>
    {error?<ErrorNotice error={error}/>:!data?<Loading/>:<CostBars rows={rows}/>}
  </section>;
}
