import { useEffect, useState } from 'react';
import { api } from '../../lib/api';
import type { Equipment, Page, Repair, User } from '../../lib/types';
import { date } from '../../lib/format';
import { Badge, Empty, ErrorNotice, Icon, Loading } from '../../components/UI';
import { ProcurementOverview } from './ProcurementOverview';
import { EquipmentStatusCharts } from './EquipmentStatusCharts';

const cards = [
  { label: 'Tổng thiết bị', status: '', icon: 'equipment', color: 'teal' },
  { label: 'Đang sử dụng', status: 'DANG_SU_DUNG', icon: 'check', color: 'green' },
  { label: 'Thiết bị báo hỏng', status: 'HONG', icon: 'alert', color: 'red' },
  { label: 'Bảo trì / sửa chữa', status: 'BAO_TRI', icon: 'wrench', color: 'amber' },
];

function EquipmentTotals() {
  const [counts, setCounts] = useState<number[]>();
  const [error, setError] = useState<unknown>();
  useEffect(() => {
    let active = true;
    Promise.all(cards.map(({status}) => api<Page<Equipment>>('/equipments?size=1' + (status ? '&status='+status : ''))))
      .then(results => { if (active) setCounts(results.map(result => result.totalItems)); })
      .catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, []);
  if (error) return <ErrorNotice error={error}/>;
  if (!counts) return <Loading/>;
  return <div className="stats-grid">{cards.map((card,i) =>
    <article className="stat-card" key={card.label}><div><span>{card.label}</span>
      <span className={'stat-icon '+card.color}><Icon name={card.icon}/></span></div>
      <strong>{counts[i].toLocaleString('vi-VN')}</strong></article>
  )}</div>;
}

function RepairOverview() {
  const [data, setData] = useState<{requests: Repair[]; waiting: number}>();
  const [error, setError] = useState<unknown>();
  useEffect(() => {
    let active = true;
    Promise.all([api<Page<Repair>>('/repair-requests?size=5'), api<Page<Repair>>('/repair-requests?status=CHO_XU_LY&size=1')])
      .then(([recent,waiting]) => { if (active) setData({requests:recent.items, waiting:waiting.totalItems}); })
      .catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, []);
  if (error) return <ErrorNotice error={error}/>;
  if (!data) return <Loading/>;
  return <div className="overview-grid">
    <section className="panel"><div className="panel-heading"><h2>Yêu cầu sửa chữa gần đây</h2>
      <a className="text-button inline-link" href="#/repairs">Xem tất cả<Icon name="arrow" size={16}/></a></div>
      {!data.requests.length ? <Empty title="Chưa có yêu cầu sửa chữa" detail="Các sự cố mới sẽ xuất hiện tại đây."/> :
        <div className="recent-list">{data.requests.map(r =>
          <a key={r.id} href="#/repairs" className="recent-item">
            <span className="recent-symbol amber"><Icon name="wrench"/></span>
            <div><strong>{r.equipmentTitle}</strong><p>#{r.id} · {r.issueDescription}</p><small>{date(r.requestDate)}</small></div>
            <Badge status={r.status}/></a>
        )}</div>}
    </section>
    <aside className="attention-card"><span className="attention-icon"><Icon name="clock" size={25}/></span>
      <span>CHỜ TIẾP NHẬN</span><strong>{data.waiting.toLocaleString('vi-VN')}</strong><p>yêu cầu đang chờ kỹ thuật viên tiếp nhận.</p>
      <a className="button primary" href="#/repairs">Mở sổ sửa chữa<Icon name="arrow" size={17}/></a>
    </aside>
  </div>;
}

export function Overview({ user }: { user: User }) {
  const [revision, setRevision] = useState(0);
  const management = user.roles.includes('ADMIN') || user.roles.includes('EQUIPMENT_MANAGER');
  const technician = !management && user.roles.includes('TECHNICIAN');
  const customRole = !management && !technician && !user.roles.includes('DEPARTMENT_STAFF');
  const showEquipment = !technician && user.permissions.includes('EQUIPMENT_READ');
  const showRepairs = (technician || customRole) && user.permissions.includes('REPAIR_READ');
  return <>
    <div className="page-title"><div><h1>Tổng quan vận hành</h1>
      <p>{management ? 'Theo dõi thiết bị các khoa và đề xuất mua bổ sung.' :
        technician ? 'Theo dõi các yêu cầu sửa chữa và số phiếu chờ tiếp nhận.' : 'Theo dõi thiết bị tại khoa bạn đang công tác.'}</p>
    </div><button className="button secondary" onClick={() => setRevision(n => n+1)}><Icon name="refresh" size={17}/>Cập nhật</button></div>
    {showEquipment && <>
      {management && <EquipmentTotals key={revision}/>}
      <EquipmentStatusCharts revision={revision} wardView={!management}/>
      {(management || customRole) && user.permissions.includes('ASSET_MANAGE') && <ProcurementOverview user={user} revision={revision}/>}
    </>}
    {showRepairs && <RepairOverview key={revision}/>}
    {!showEquipment && !showRepairs && <p>Chọn một mục trong thanh điều hướng để tiếp tục.</p>}
  </>;
}
