import { useEffect, useState } from 'react';
import { api } from '../../lib/api';
import type { Page, Repair, User } from '../../lib/types';
import { date } from '../../lib/format';
import { Badge, Empty, ErrorNotice, Icon, Loading } from '../../components/UI';
import { labels } from '../workspace/schema';
import { Performance } from './Performance';
import { ProcurementOverview } from './ProcurementOverview';
import { EquipmentStatusCharts } from './EquipmentStatusCharts';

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

type SystemSummary = {
  accounts:number;activeAccounts:number;roles:number;
  events:{id:number;entityType:string;entityId:number;action:string;username:string;occurredAt:string}[];
};
const objects:Record<string,string>={users:'Tài khoản',roles:'Vai trò',procurements:'Mua sắm',liquidations:'Thanh lý',
  transfers:'Điều chuyển',equipment:'Thiết bị',inventories:'Kiểm kê',stock_lots:'Lô vật tư'};
const actions:Record<string,string>={CREATED:'Lập phiếu',CLOSED:'Đóng kiểm kê',ITEM_CHECKED:'Ghi kết quả',
  ROLES_CHANGED:'Gán vai trò',PERMISSIONS_CHANGED:'Cập nhật quyền',PASSWORD_RESET:'Đặt lại mật khẩu',
  COMMISSION_ACCEPT:'Nghiệm thu',COMMISSION_RECEIVE:'Nhận máy',COMMISSION_RETURN:'Trả hồ sơ'};
function SystemOverview({revision}:{revision:number}){
  const [data,setData]=useState<SystemSummary>();
  const [error,setError]=useState<unknown>();
  useEffect(()=>{
    let live=true;
    setError(undefined);
    api<SystemSummary>('/administration/overview').then(r=>{if(live)setData(r);}).catch(e=>{if(live)setError(e);});
    return ()=>{live=false;};
  },[revision]);
  if(error)return <ErrorNotice error={error}/>;
  if(!data)return <Loading/>;
  return <>
    <div className="system-links">
      <a href="#/accounts" className="panel"><strong>Quản lý tài khoản</strong><span>{data.activeAccounts} đang hoạt động · {data.accounts-data.activeAccounts} đã khóa</span></a>
      <a href="#/roles" className="panel"><strong>Phân quyền hệ thống</strong><span>{data.roles} vai trò</span></a>
    </div>
    <section className="panel eq-charts">
      <h2>Nhật ký hoạt động gần đây</h2>
      {!data.events.length ? <p>Chưa có hoạt động được ghi nhận.</p> :
        <div className="table-scroll"><table><thead><tr><th>Thời điểm</th><th>Tài khoản</th><th>Hoạt động</th><th>Đối tượng</th></tr></thead>
        <tbody>{data.events.map(e=><tr key={e.id}>
          <td>{date(e.occurredAt)}</td><td>{e.username}</td>
          <td>{actions[e.action]||labels[e.action]||e.action}</td><td>{objects[e.entityType]||e.entityType} #{e.entityId}</td>
        </tr>)}</tbody></table></div>}
    </section>
  </>;
}

export function Overview({ user }: { user: User }) {
  const [revision, setRevision] = useState(0);
  const admin=user.roles.includes('ADMIN');
  const director=user.roles.includes('DIRECTOR') && user.permissions.includes('ASSET_DECIDE');
  const management = director || user.roles.includes('EQUIPMENT_MANAGER');
  const technician = !management && user.roles.includes('TECHNICIAN');
  const customRole = !management && !technician && !user.roles.includes('DEPARTMENT_STAFF');
  const showEquipment = !technician && user.permissions.includes('EQUIPMENT_READ');
  const showRepairs = (technician || customRole) && user.permissions.includes('REPAIR_READ');
  return <>
    <div className="page-title"><div><h1>Tổng quan vận hành</h1>
      <p>{admin?'Quản trị tài khoản, phân quyền và theo dõi hoạt động hệ thống.':
        director?'Ban giám đốc · Theo dõi toàn viện và quyết định mua sắm, thanh lý sau thẩm định.':
        management ? 'Quản lý thiết bị các khoa và thẩm định đề xuất mua sắm, thanh lý.' :
        technician ? 'Theo dõi các yêu cầu sửa chữa và số phiếu chờ tiếp nhận.' : 'Theo dõi thiết bị tại khoa bạn đang công tác.'}</p>
    </div><button className="button secondary" onClick={() => setRevision(n => n+1)}><Icon name="refresh" size={17}/>Cập nhật</button></div>
    {admin && <SystemOverview revision={revision}/>}
    {director && <div className="director-links"><a className="button secondary" href="#/assets">Sổ mua sắm</a>
      <a className="button secondary" href="#/assets/liquidations">Phiếu thanh lý</a></div>}
    {showEquipment && <>
      {director && <ProcurementOverview user={user} revision={revision}/>}
      <EquipmentStatusCharts revision={revision} wardView={!management}/>
      {management && (director||user.permissions.includes('ASSET_MANAGE')) && <Performance revision={revision}/>}
      {(management || customRole) && user.permissions.includes('ASSET_MANAGE') && <ProcurementOverview user={user} revision={revision}/>}
    </>}
    {showRepairs && <RepairOverview key={revision}/>}
    {!admin && !showEquipment && !showRepairs && <p>Chọn một mục trong thanh điều hướng để tiếp tục.</p>}
  </>;
}
