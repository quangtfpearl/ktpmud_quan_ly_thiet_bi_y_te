import { useCallback, useEffect, useState } from 'react';
import { api, client } from './lib/api';
import type { User } from './lib/types';
import { roleNames } from './lib/format';
import { Icon, Logo } from './components/UI';
import { Login } from './features/auth/Login';
import { EquipmentPage } from './features/equipment/EquipmentPage';
import { RepairPage } from './features/repair/RepairPage';
import { Overview } from './features/overview/Overview';
import { Workspace } from './features/workspace/Workspace';

const navigation = [
  { path: 'overview', label: 'Tổng quan', icon: 'grid' },
  { path: 'equipments', label: 'Thiết bị y tế', icon: 'equipment' },
  { path: 'repairs', label: 'Yêu cầu sửa chữa', icon: 'wrench' },
  { path: 'care', label: 'Bảo hành / bảo trì', icon: 'clock' },
  { path: 'assets', label: 'Nghiệp vụ tài sản', icon: 'equipment' },
  { path: 'stock', label: 'Kho vật tư', icon: 'building' },
  { path: 'catalogs', label: 'Danh mục', icon: 'grid' },
  { path: 'departments', label: 'Khoa phòng / nhân sự', icon: 'building' },
  { path: 'accounts', label: 'Tài khoản', icon: 'shield' },
  { path: 'roles', label: 'Vai trò / quyền', icon: 'shield' },
  { path: 'profile', label: 'Tài khoản của tôi', icon: 'clock' },
];
function currentPage() { const path = window.location.hash.replace('#/', ''); return path==='assets/liquidations' ? path : navigation.some(n => n.path === path) ? path : 'overview'; }
export function App() {
  const [user, setUser] = useState<User>(); const [page, setPage] = useState(currentPage);
  const [message, setMessage] = useState(''); const [toast, setToast] = useState(''); const [logoutBusy, setLogoutBusy] = useState(false);
  useEffect(() => { const update = () => setPage(currentPage()); window.addEventListener('hashchange', update); return () => window.removeEventListener('hashchange', update); }, []);
  useEffect(() => { const expire = () => { setUser(undefined); setToast(''); setMessage('Phiên đăng nhập đã kết thúc. Vui lòng đăng nhập lại.'); }; window.addEventListener('session-expired', expire); return () => window.removeEventListener('session-expired', expire); }, []);
  useEffect(() => { if (!toast) return; const timeout = window.setTimeout(() => setToast(''), 6000); return () => window.clearTimeout(timeout); }, [toast]);
  useEffect(()=>{const update=()=>{api<User>('/auth/me').then(setUser).catch(()=>{});};window.addEventListener('profile-updated',update);return()=>window.removeEventListener('profile-updated',update);},[]);
  const notify = useCallback((text: string) => setToast(text), []);
  async function logout() {
    setLogoutBusy(true);
    try { await client.logout(); setMessage('Đã đăng xuất. Bạn có thể đăng nhập bằng tài khoản khác.'); }
    catch { setMessage('Đã thoát giao diện. Không xác nhận được thu hồi phiên trên máy chủ; phiên có thể còn hiệu lực đến khi hết hạn.'); }
    finally { setUser(undefined); setToast(''); setLogoutBusy(false); }
  }
  if (!user) return <Login message={message} onLogin={next => { setUser(next); setMessage(''); window.location.hash = '/overview'; setPage('overview'); }}/>;
  const section=page.split('/')[0];
  const label = navigation.find(n => n.path === section)!.label;
  const allowed=(path:string)=>{
    if(user.roles.includes('ADMIN') && !['overview','accounts','roles','profile'].includes(path))return false;
    if(user.roles.includes('DIRECTOR') && !['overview','equipments','assets','profile'].includes(path))return false;
    return path==='stock'?user.permissions.includes('STOCK_READ'):path==='departments'?user.permissions.includes('DEPARTMENT_MANAGE'):path==='accounts'?user.permissions.includes('USER_MANAGE'):path==='roles'?user.roles.includes('ADMIN'):path==='repairs'?user.permissions.includes('REPAIR_READ'):['equipments','care','assets','catalogs'].includes(path)?user.permissions.includes('EQUIPMENT_READ'):true;
  };
  return <div className="app-shell">
    <aside className="sidebar"><a className="brand-link" href="#/overview" aria-label="MedEquip — Tổng quan"><Logo/></a><div className="workspace-label">KHÔNG GIAN QUẢN LÝ</div><nav aria-label="Điều hướng chính">{navigation.filter(n=>allowed(n.path)).map(n => <a key={n.path} href={`#/${n.path}`} className={section === n.path ? 'active' : ''} aria-current={section === n.path ? 'page' : undefined}><Icon name={n.icon}/><span>{n.label}</span>{section === n.path && <i/>}</a>)}</nav>
      <div className="sidebar-bottom"><p className="sidebar-foot">Đồ án Quản lý Thiết bị Y tế</p></div>
    </aside>
    <div className="main-shell"><header className="topbar"><div className="breadcrumb"><Icon name="building" size={17}/><span>Quản lý thiết bị</span><span>/</span><strong>{label}</strong></div><div className="profile"><span className="avatar">{(user.displayName || user.username).slice(0, 1).toUpperCase()}</span><div><strong>{user.displayName || user.username}</strong><small>{user.roles.map(r => roleNames[r] || r).join(', ')}</small></div><button className="icon-button logout-button" title="Đăng xuất" aria-label="Đăng xuất" disabled={logoutBusy} onClick={logout}><Icon name="logout"/></button></div></header>
      <main className="main-content" key={user.id}>{!allowed(section)?<p>Bạn không có quyền mở mục này.</p>:page === 'overview' ? <Overview user={user}/> : page === 'equipments' ? <EquipmentPage user={user} notify={notify}/> : page==='repairs'?<RepairPage user={user} notify={notify}/>:<Workspace key={page} page={section} initialTab={page.split('/')[1]} user={user} notify={notify}/>}</main>
      <footer className="app-footer"><span>MedEquip · Quản lý Thiết bị Y tế</span><span>Phiên bản đồ án 0.2</span></footer>
    </div>{toast && <div role="status" className="toast"><Icon name="check"/><span>{toast}</span><button className="icon-button" onClick={() => setToast('')} aria-label="Đóng thông báo"><Icon name="close" size={17}/></button></div>}
  </div>;
}
