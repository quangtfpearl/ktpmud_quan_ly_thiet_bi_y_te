import { useEffect, useState } from 'react';
import { api, query } from '../../lib/api';
import type { Page, Repair, User } from '../../lib/types';
import { date, priorities, repairStatuses } from '../../lib/format';
import { Badge, Empty, ErrorNotice, Icon, Loading, Pagination } from '../../components/UI';
import { RepairDetail } from './RepairDetail';

export function RepairPage({ user, notify }: { user: User; notify: (s: string) => void }) {
  const [data, setData] = useState<Page<Repair>>(); const [error, setError] = useState<unknown>();
  const [loading, setLoading] = useState(true); const [status, setStatus] = useState('');
  const [page, setPage] = useState(0); const [revision, setRevision] = useState(0); const [detail, setDetail] = useState<number>();
  useEffect(() => { let active = true; setError(undefined); setLoading(true); setData(undefined);
    api<Page<Repair>>(`/repair-requests${query({ status, page, size: 10 })}`).then(r => { if (active) setData(r); })
      .catch(e => { if (active) setError(e); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [status, page, revision]);
  return <>
    <div className="page-title"><div><span className="eyebrow">PHỐI HỢP XỬ LÝ</span><h1>Yêu cầu sửa chữa</h1><p>Theo dõi sự cố từ khi báo hỏng đến khi hoàn tất xử lý.</p></div><a className="button secondary" href="#/equipments"><Icon name="plus"/>Báo hỏng từ thiết bị</a></div>
    <section className="panel"><div className="panel-heading"><h2>Sổ theo dõi sửa chữa {data && <span className="count">{data.totalItems}</span>}</h2><button className="button ghost compact" disabled={loading} onClick={() => setRevision(n => n + 1)}><Icon name="refresh" size={17}/>Tải lại</button></div>
      <div className="tabs" role="group" aria-label="Lọc trạng thái yêu cầu">{[['', 'Tất cả'], ...Object.entries(repairStatuses)].map(([key, label]) => <button key={key} aria-pressed={status === key} className={status === key ? 'active' : ''} onClick={() => { setStatus(key); setPage(0); }}>{label}</button>)}</div>
      <div className="panel-notice"><ErrorNotice error={error}/></div>
      {loading ? <Loading/> : !data ? <Empty title="Chưa tải được yêu cầu" detail="Kiểm tra kết nối rồi bấm Tải lại."/> : !data.items.length ? <Empty title="Chưa có yêu cầu phù hợp" detail="Báo hỏng từ hồ sơ thiết bị hoặc chọn trạng thái khác."/> : <div className="table-scroll"><table><thead><tr><th>Yêu cầu / thiết bị</th><th>Sự cố</th><th>Ưu tiên</th><th>Trạng thái</th><th className="align-right">Thao tác</th></tr></thead><tbody>{data.items.map(r => <tr key={r.id}><td><button className="text-button title-link" onClick={() => setDetail(r.id)}>#{r.id} · {r.equipmentTitle}</button><small className="cell-small">{r.equipmentCode} · {date(r.requestDate)}</small></td><td><span className="issue-truncate" title={r.issueDescription}>{r.issueDescription}</span></td><td><span className={`priority priority-${r.priority}`}>{priorities[r.priority]}</span></td><td><Badge status={r.status}/></td><td className="align-right"><button className="text-button" onClick={() => setDetail(r.id)}>{user.permissions.includes('REPAIR_PROCESS') && r.status !== 'DA_XU_LY' ? 'Xem & xử lý' : 'Xem chi tiết'}</button></td></tr>)}</tbody></table></div>}
      {data && !loading && <Pagination page={page} pages={data.totalPages} total={data.totalItems} onPage={setPage}/>}
    </section>
    {detail !== undefined && <RepairDetail id={detail} user={user} onClose={() => setDetail(undefined)} onChanged={() => setRevision(r => r + 1)} notify={notify}/>}
  </>;
}
