import { useEffect, useState } from 'react';
import { api } from '../../lib/api';
import type { Equipment, Page, Repair, User } from '../../lib/types';
import { date } from '../../lib/format';
import { Badge, Empty, ErrorNotice, Icon, Loading } from '../../components/UI';

type Snapshot = { total: number; running: number; broken: number; maintenance: number; waiting: number; requests: Repair[] };
export function Overview({ user }: { user: User }) {
  const canRead=user.permissions.includes('EQUIPMENT_READ'),canRepair=user.permissions.includes('REPAIR_READ');
  const [data, setData] = useState<Snapshot>(); const [error, setError] = useState<unknown>(); const [revision, setRevision] = useState(0);
  useEffect(() => { let active = true; setError(undefined); setData(undefined);
    if(!canRead)return;
    Promise.all([
      api<Page<Equipment>>('/equipments?size=1'), api<Page<Equipment>>('/equipments?status=DANG_SU_DUNG&size=1'),
      api<Page<Equipment>>('/equipments?status=HONG&size=1'), api<Page<Equipment>>('/equipments?status=BAO_TRI&size=1'),
      canRepair?api<Page<Repair>>('/repair-requests?status=CHO_XU_LY&size=1'):Promise.resolve({totalItems:0}), canRepair?api<Page<Repair>>('/repair-requests?size=5'):Promise.resolve({items:[] as Repair[]}),
    ]).then(([all, running, broken, maintenance, waiting, recent]) => { if (active) setData({ total: all.totalItems, running: running.totalItems, broken: broken.totalItems, maintenance: maintenance.totalItems, waiting: waiting.totalItems, requests: recent.items }); })
      .catch(e => { if (active) setError(e); }); return () => { active = false; };
  }, [revision,canRead,canRepair]);
  return <>
    <div className="page-title"><div><span className="eyebrow">KHÔNG GIAN LÀM VIỆC</span><h1>Tổng quan vận hành</h1><p>Xin chào {user.displayName || user.username}, cùng theo dõi tình trạng thiết bị hôm nay.</p></div><button className="button secondary" onClick={() => setRevision(n => n + 1)}><Icon name="refresh" size={17}/>Cập nhật</button></div>
    {!canRead&&<p>Chọn Tài khoản của tôi để quản lý hồ sơ và các phiên truy cập.</p>}
    <ErrorNotice error={error}/>{!data ? canRead&&!error && <Loading/> : <>
      <div className="stats-grid">{[
        { label: 'Tổng thiết bị', value: data.total, icon: 'equipment', color: 'teal', sub: 'Trong phạm vi truy cập' },
        { label: 'Đang sử dụng', value: data.running, icon: 'check', color: 'green', sub: 'Sẵn sàng vận hành' },
        { label: 'Thiết bị báo hỏng', value: data.broken, icon: 'alert', color: 'red', sub: 'Cần theo dõi xử lý' },
        { label: 'Đang sửa chữa', value: data.maintenance, icon: 'wrench', color: 'amber', sub: 'Kỹ thuật viên phụ trách' },
      ].map(card => <article className="stat-card" key={card.label}><div><span>{card.label}</span><span className={`stat-icon ${card.color}`}><Icon name={card.icon}/></span></div><strong>{card.value.toLocaleString('vi-VN').padStart(2, '0')}</strong><small>{card.sub}</small></article>)}</div>
      {canRepair&&<div className="overview-grid"><section className="panel"><div className="panel-heading"><h2>Yêu cầu gần đây</h2><a className="text-button inline-link" href="#/repairs">Xem tất cả<Icon name="arrow" size={16}/></a></div>{!data.requests.length ? <Empty title="Chưa có yêu cầu sửa chữa" detail="Sự cố mới sẽ được hiển thị tại đây."/> : <div className="recent-list">{data.requests.map(r => <a key={r.id} href="#/repairs" className="recent-item"><span className={`recent-symbol ${r.status === 'DA_XU_LY' ? 'green' : 'amber'}`}><Icon name={r.status === 'DA_XU_LY' ? 'check' : 'wrench'}/></span><div><strong>{r.equipmentTitle}</strong><p>#{r.id} · {r.issueDescription}</p><small>{date(r.requestDate)}</small></div><Badge status={r.status}/></a>)}</div>}</section>
        <div className="overview-aside"><section className="attention-card"><span className="attention-icon"><Icon name="clock" size={25}/></span><span>CHỜ TIẾP NHẬN</span><strong>{data.waiting.toLocaleString('vi-VN')}</strong><p>yêu cầu cần được kỹ thuật viên xem xét và xử lý.</p><a className="button primary" href="#/repairs">Mở sổ sửa chữa<Icon name="arrow" size={17}/></a></section><section className="scope-note"><Icon name="shield"/><div><h3>Đúng quyền, đúng phạm vi</h3><p>Số liệu được lấy trực tiếp từ hệ thống theo tài khoản đang đăng nhập.</p></div></section></div>
      </div>}
      <section className="workflow-strip"><div><span className="eyebrow">QUY TRÌNH DEMO</span><h3>Theo dõi trọn vẹn một yêu cầu</h3></div><div><span><b>01</b>Báo hỏng</span><Icon name="arrow" size={16}/><span><b>02</b>Tiếp nhận</span><Icon name="arrow" size={16}/><span><b>03</b>Ghi kết quả</span><Icon name="arrow" size={16}/><span><b>04</b>Lưu lịch sử</span></div></section>
    </>}
  </>;
}
