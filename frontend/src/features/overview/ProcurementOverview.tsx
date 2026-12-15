import { useEffect, useState } from 'react';
import { api, query } from '../../lib/api';
import { money } from '../../lib/format';
import type { Page, User } from '../../lib/types';
import { Empty, ErrorNotice, Loading, Pagination } from '../../components/UI';
import { CommandForm } from '../workspace/Workspace';
import './procurement.css';

type DepartmentDemand = { id: number; name: string; requests: number; estimatedCost: number | null; missingCost: number };
type Request = {
  id: number; version: number; appraisedByUserId?:number; appraisalNote?:string; appraiserName?:string; requestedByUserId: number; departmentName: string; title: string;
  requestDate: string; estimatedCost: number | null; deviceName: string | null;
  requestedQuantity: number | null; working: number | null; unavailable: number | null; suspended: number | null;
};
type Summary = { departments: DepartmentDemand[]; tickets: Page<Request> };

export function ProcurementOverview({user, revision}: { user: User; revision: number }) {
  const director=user.permissions.includes('ASSET_DECIDE');
  const primary=director?'Duyệt':'Thẩm định và trình';
  const stage=director?'chờ phê duyệt':'chờ thẩm định';
  const [department, setDepartment] = useState<number>();
  const [page, setPage] = useState(0);
  const [noWorking, setNoWorking] = useState(false);
  const [refresh, setRefresh] = useState(0);
  const [data, setData] = useState<Summary>();
  const [error, setError] = useState<unknown>();
  const [decision, setDecision] = useState<{ ticket: Request; approve: boolean }>();
  const [notice, setNotice] = useState('');

  useEffect(() => {
    let active = true;
    setData(undefined);
    setError(undefined);
    api<Summary>('/assets/procurements/overview' + query({departmentId: department, page, size: 6, noWorking: noWorking ? 'true' : undefined}))
      .then(summary => {
        if (!active) return;
        if (department && !summary.departments.some(d => d.id === department)) {
          setDepartment(undefined);
          setPage(0);
        } else if (page > 0 && page >= summary.tickets.totalPages) {
          setPage(Math.max(0, summary.tickets.totalPages - 1));
        } else setData(summary);
      }).catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, [department, page, noWorking, refresh, revision]);

  const filter = (id?: number) => { setDepartment(id); setPage(0); };
  const selectedName = data?.departments.find(d => d.id === department)?.name;
  return <section className="panel procurement-panel" aria-label="Điều hành mua sắm">
    <div className="panel-heading"><h2>Nhu cầu mua bổ sung</h2><a className="text-button" href="#/assets">Sổ mua sắm</a></div>
    {notice && <p role="status">{notice}</p>}
    {error ? <><ErrorNotice error={error}/><button className="button secondary" onClick={()=>setRefresh(n=>n+1)}>Tải lại</button></>
      : !data ? <Loading/> : !data.departments.length ? <Empty title={`Không có đề xuất ${stage}`} detail={director?"Đề xuất sẽ xuất hiện sau khi quản lý thẩm định.":"Các khoa có thể lập đề xuất tại Nghiệp vụ tài sản → Mua sắm."}/> : <>
        <div className="demand-summary"><table>
          <caption>Đề xuất {stage} theo khoa</caption>
          <thead><tr><th scope="col">Khoa</th><th scope="col">Số phiếu</th><th scope="col">Dự toán</th></tr></thead>
          <tbody>{data.departments.map(d => <tr key={d.id} className={department===d.id?'selected':''}>
            <th scope="row"><button type="button" aria-pressed={department===d.id} onClick={()=>filter(d.id)}>{d.name}</button></th>
            <td>{d.requests}</td><td>{d.missingCost===d.requests?'Chưa có dự toán':money(d.estimatedCost)}
              {d.missingCost>0 && d.missingCost<d.requests && <small>{d.missingCost} phiếu chưa có dự toán</small>}</td>
          </tr>)}</tbody>
        </table></div>
        <div className="panel-heading"><h3>{selectedName ? `Đề xuất của ${selectedName}` : 'Đề xuất của các khoa'}</h3>
          {department && <button className="text-button" onClick={()=>filter()}>Xem tất cả khoa</button>}</div>
        <label className="demand-filter"><input type="checkbox" checked={noWorking} onChange={e=>{setNoWorking(e.target.checked);setPage(0);}}/>
          Chỉ xem phiếu của khoa chưa có máy cùng loại ở trạng thái đang sử dụng</label>
        {!data.tickets.totalItems && <p>Không có phiếu phù hợp với bộ lọc.</p>}
        <div className="demand-list">{data.tickets.items.map(t => {
          const mayApprove = t.requestedByUserId !== user.id && t.appraisedByUserId!==user.id && (director||user.roles.includes('EQUIPMENT_MANAGER'));
          return <article key={t.id}>
            <div><small>Phiếu #{t.id} · {t.departmentName} · {t.requestDate?.split('-').reverse().join('/')}</small>
              <h4>{t.title}</h4>
              {t.appraisalNote&&<p><strong>{t.appraiserName || "Ý kiến thẩm định"}</strong> · {t.appraisalNote}</p>}
              {t.deviceName ? <><p>Đề nghị mua <strong>{t.requestedQuantity} × {t.deviceName}</strong></p>
                <p>Cùng loại tại khoa: {t.working} đang sử dụng · {t.unavailable} hỏng hoặc bảo trì · {t.suspended} tạm ngừng sử dụng</p></>
                : <p>Phiếu chưa ghi loại thiết bị và số lượng để đối chiếu.</p>}
            </div>
            <div className="demand-actions"><strong>{money(t.estimatedCost)}</strong>
              {mayApprove ? <div><button className="button secondary compact" onClick={()=>setDecision({ticket:t,approve:false})}>Từ chối</button>
                <button className="button primary compact" onClick={()=>setDecision({ticket:t,approve:true})}>{primary}</button></div> : <small>Chờ người khác xét duyệt</small>}</div>
          </article>;
        })}</div>
        <Pagination page={page} pages={data.tickets.totalPages} total={data.tickets.totalItems} onPage={setPage}/>
      </>}
    {decision && <CommandForm command={{
      title: `${decision.approve?primary:'Từ chối'} phiếu #${decision.ticket.id} · ${decision.ticket.departmentName} · ${decision.ticket.title}`,
      path: `/assets/procurements/${decision.ticket.id}/${director?(decision.approve?'approve':'reject'):(decision.approve?'appraise':'decline')}`,
      initial: {version:decision.ticket.version},
      fields:[{key:'note',label:decision.approve?(director?'Ghi chú quyết định':'Ý kiến thẩm định'):'Lý do từ chối',type:'textarea',max:500,required:!director||!decision.approve}]
    }} onClose={()=>{setDecision(undefined);setRefresh(n=>n+1);}} onSaved={()=>{
      setNotice(`Đã ${decision.approve?(director?'duyệt':'trình Ban giám đốc'):'từ chối'} phiếu #${decision.ticket.id}.`);
      setDecision(undefined);setRefresh(n=>n+1);
    }}/>}
  </section>;
}
