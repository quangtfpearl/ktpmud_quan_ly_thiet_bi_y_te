import { useEffect, useState, type FormEvent } from 'react';
import { api, query } from '../../lib/api';
import type { Catalogs, Equipment, Named, Page, User } from '../../lib/types';
import { equipmentStatuses } from '../../lib/format';
import { Badge, Empty, ErrorNotice, Icon, Loading, Pagination } from '../../components/UI';
import { ArchiveDialog } from './ArchiveDialog';
import { ExcelActions } from './ExcelActions';
import './equipment.css';
import { EquipmentForm } from './EquipmentForm';
import { stages } from './Lifecycle';
import { EquipmentDetail } from './EquipmentDetail';
import { ReportForm } from '../repair/ReportForm';

export function EquipmentPage({ user, notify }: { user: User; notify: (s: string) => void }) {
  const [departments, setDepartments] = useState<Named[]>([]);
  const [catalogs, setCatalogs] = useState<Catalogs>();
  const [data, setData] = useState<Page<Equipment>>();
  const [loading, setLoading] = useState(true); const [error, setError] = useState<unknown>();
  const [term, setTerm] = useState(''); const [q, setQ] = useState('');
  const [departmentId, setDepartment] = useState(''); const [status, setStatus] = useState('');
  const [page, setPage] = useState(0); const [revision, setRevision] = useState(0);
  const [archived, setArchived] = useState(false);
  const [selected, setSelected] = useState<Equipment>();
  const [detail, setDetail] = useState<number>(); const [report, setReport] = useState<Equipment>();
  const [edit, setEdit] = useState<Equipment | 'new'>();
  const write = user.permissions.includes('EQUIPMENT_WRITE'); const canReport = user.permissions.includes('REPAIR_REQUEST');
  useEffect(() => { let active = true;
    Promise.all([api<Named[]>('/departments'), ...(write ? [api<Catalogs>('/catalogs')] : [])])
      .then(([deps, cats]) => { if (active) { setDepartments(deps as Named[]); if (cats) setCatalogs(cats as Catalogs); } })
      .catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, [write, revision]);
  useEffect(() => { let active = true; setLoading(true); setError(undefined); setData(undefined);
    api<Page<Equipment>>(`/equipments${query({ q, departmentId, status, archived: String(archived), page, size: 10 })}`).then(result => { if (active) { if (page > 0 && !result.items.length) setPage(page - 1); else setData(result); } })
      .catch(e => { if (active) setError(e); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [q, departmentId, status, archived, page, revision]);
  function search(event: FormEvent) { event.preventDefault(); setPage(0); setQ(term.trim()); }
  function saved(message: string) { setSelected(undefined); setReport(undefined); setEdit(undefined); setDetail(undefined); setRevision(r => r + 1); notify(message); }
  return <>
    <div className="page-title equipment-title">
      <div><span className="eyebrow">HỒ SƠ TẬP TRUNG</span><h1>Thiết bị y tế</h1>
        <p>{archived ? 'Tra cứu hồ sơ đã xóa và khôi phục khi cần.' : 'Tra cứu và theo dõi thiết bị trong phạm vi được phân quyền.'}</p>
      </div>
      <div className="equipment-tools">
        <ExcelActions filters={{q, departmentId, status, archived: String(archived)}} total={data?.totalItems}
          catalogs={catalogs} departments={departments} canImport={write && !archived}
          onSaved={message=>{setPage(0);setQ('');setTerm('');setDepartment('');setStatus('');saved(message);}}/>
        {write && !archived && <button className="button primary" disabled={!catalogs} onClick={() => setEdit('new')}><Icon name="plus"/>Thêm thiết bị</button>}
      </div>
    </div>
    {write && <div className="equipment-switch" role="group" aria-label="Danh sách hồ sơ">
      {[false,true].map(mode=><button key={String(mode)} aria-pressed={archived===mode} onClick={()=>{
        setArchived(mode);setPage(0);setQ('');setTerm('');setDepartment('');setStatus('');
      }}>{mode?'Đã xóa':'Đang theo dõi'}</button>)}
    </div>}
    <section className="panel"><div className="panel-heading"><h2>{archived?'Thiết bị đã xóa':'Danh sách thiết bị'} {data && <span className="count">{data.totalItems}</span>}</h2><button className="button ghost compact" onClick={() => setRevision(n => n + 1)} disabled={loading}><Icon name="refresh" size={17}/>Tải lại</button></div>
      <div className="filters"><form className="search-box" onSubmit={search}><Icon name="search"/><input aria-label="Tìm thiết bị" placeholder="Tìm theo mã hoặc tên thiết bị…" value={term} onChange={e => setTerm(e.target.value)}/><button className="button secondary compact">Tìm</button></form>
        <select aria-label="Lọc khoa phòng" value={departmentId} onChange={e => { setDepartment(e.target.value); setPage(0); }}><option value="">Tất cả khoa/phòng</option>{departments.map(d => <option value={d.id} key={d.id}>{d.name}</option>)}</select>
        <select aria-label="Lọc trạng thái thiết bị" value={status} onChange={e => { setStatus(e.target.value); setPage(0); }}><option value="">Tất cả trạng thái</option>{Object.entries(equipmentStatuses).map(([key, label]) => <option value={key} key={key}>{label}</option>)}</select>
      </div><div className="panel-notice"><ErrorNotice error={error}/></div>
      {loading ? <Loading/> : !data ? <Empty title="Chưa tải được danh sách" detail="Kiểm tra kết nối rồi bấm Tải lại."/> : !data.items.length ? <Empty/> : <div className="table-scroll"><table><thead><tr><th>Thiết bị</th><th>Khoa / phòng</th><th>{archived?'Lý do xóa':'Model / Serial'}</th><th>Trạng thái</th><th className="align-right">Thao tác</th></tr></thead><tbody>{data.items.map(e => <tr key={e.id}><td><div className="device-cell"><span className="device-icon"><Icon name="equipment"/></span><div><button className="text-button title-link" onClick={() => setDetail(e.id)}>{e.title}</button><small>{e.code} · {e.deviceName}</small></div></div></td><td>{e.departmentName}</td><td>{archived ? <span className="archive-note">{e.archiveReason}</span> : <><span>{e.model || '—'}</span><small className="cell-small">{e.serial || 'Chưa có serial'}</small></>}</td><td><Badge status={e.status}/>{e.commissioningStage && e.commissioningStage!=='DA_NHAN' && <small className="cell-small">{stages[e.commissioningStage]}</small>}{e.openCorrectiveCount>0 && <small className="cell-small">Cần khắc phục ({e.openCorrectiveCount})</small>}</td><td><div className="row-actions"><button className="text-button" onClick={() => setDetail(e.id)}>Chi tiết</button>{!archived && write && e.commissioningStage!=='CHO_BAN_GIAO' && e.status!=='DA_THANH_LY' && <button className="text-button" disabled={!catalogs} onClick={() => setEdit(e)}>Sửa hồ sơ</button>}{!archived && canReport && (!e.commissioningStage||e.commissioningStage==='DA_NHAN') && e.status !== 'DA_THANH_LY' && <button className="text-button danger-text" onClick={() => setReport(e)}>Báo hỏng</button>}
        {write && <button className={archived?'text-button':'text-button danger-text'} onClick={()=>setSelected(e)}>{archived?'Khôi phục':'Xóa'}</button>}
      </div></td></tr>)}</tbody></table></div>}
      {data && !loading && <Pagination page={page} pages={data.totalPages} total={data.totalItems} onPage={setPage}/>}
    </section><p className="page-footnote"><Icon name="shield" size={15}/> Danh sách phản ánh phạm vi truy cập của tài khoản đang đăng nhập.</p>
    {selected && <ArchiveDialog equipment={selected} onClose={()=>setSelected(undefined)} onSaved={saved}/>}
    {detail !== undefined && <EquipmentDetail user={user} onSaved={saved} id={detail} onClose={() => setDetail(undefined)} canAssign={user.permissions.includes('EQUIPMENT_ASSIGN')} onReport={canReport ? e => { setDetail(undefined); setReport(e); } : undefined}/>}
    {report && <ReportForm equipment={report} onClose={() => setReport(undefined)} onSaved={() => saved('Đã gửi yêu cầu sửa chữa. Thiết bị được ghi nhận báo hỏng.')}/>}
    {edit && catalogs && <EquipmentForm equipment={edit === 'new' ? undefined : edit} departments={departments} catalogs={catalogs} onClose={() => setEdit(undefined)} onSaved={() => saved(edit==='new'?'Đã lưu. Mở Chi tiết để nghiệm thu bằng tài khoản quản lý khác.':'Đã lưu hồ sơ thiết bị.')}/>}
  </>;
}
