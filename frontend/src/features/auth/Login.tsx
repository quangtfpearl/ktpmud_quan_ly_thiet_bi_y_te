import { useState, type FormEvent } from 'react';
import { client } from '../../lib/api';
import type { User } from '../../lib/types';
import { ErrorNotice, Icon, Logo } from '../../components/UI';

export function Login({ onLogin, message }: { onLogin: (u: User) => void; message: string }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [visible, setVisible] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<unknown>();
  async function submit(event: FormEvent) {
    event.preventDefault(); setBusy(true); setError(undefined);
    try { onLogin(await client.login(username.trim(), password)); setPassword(''); }
    catch (e) { setError(e); }
    finally { setBusy(false); }
  }
  return <main className="login-page">
    <section className="login-story"><Logo/><div className="login-story-body"><span className="eyebrow">KẾT NỐI HỒ SƠ · CHỦ ĐỘNG VẬN HÀNH</span><h1>Mỗi thiết bị.<br/>Một hành trình<br/><em>được theo dõi.</em></h1><p>Tra cứu hồ sơ, ghi nhận sự cố và phối hợp sửa chữa trên cùng một hệ thống.</p>
      <div className="device-illustration" aria-hidden="true"><div className="monitor-top"><span>THEO DÕI THIẾT BỊ</span><i/></div><svg viewBox="0 0 400 110"><path d="M0 70h80l20-20 25 40 33-80 30 95 22-35h65l15-25 15 25h95"/></svg><div className="monitor-bottom"><span>Hồ sơ tập trung</span><span>Lịch sử rõ ràng</span></div></div>
    </div><div className="login-story-foot"><Icon name="shield" size={17}/> Dữ liệu được truy cập theo vai trò và khoa/phòng</div></section>
    <section className="login-form-side"><div className="login-form-wrap"><span className="pill">BẢN DEMO ĐỒ ÁN</span><h2>Chào mừng trở lại</h2><p className="muted">Đăng nhập để truy cập không gian làm việc của bạn.</p>
      {message && <div className="notice info" role="status">{message}</div>}<ErrorNotice error={error}/>
      <form onSubmit={submit} className="login-form"><label>Tên đăng nhập<input autoComplete="username" autoFocus required maxLength={255} placeholder="Nhập tên đăng nhập" value={username} onChange={e => setUsername(e.target.value)}/></label>
        <label>Mật khẩu<div className="password-wrap"><input autoComplete="current-password" required maxLength={72} type={visible ? 'text' : 'password'} placeholder="Nhập mật khẩu" value={password} onChange={e => setPassword(e.target.value)}/><button type="button" aria-label={visible ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'} aria-pressed={visible} className="icon-button" onClick={() => setVisible(!visible)}><Icon name="eye"/></button></div></label>
        <button className="button primary login-submit" disabled={busy}>{busy ? 'Đang đăng nhập…' : 'Đăng nhập'}<Icon name="arrow" size={18}/></button>
      </form><div className="demo-note"><strong>Tài khoản thử nghiệm</strong><p><code>admin</code> · <code>manager</code> · <code>staff</code> · <code>technician</code></p><p>Dùng mật khẩu demo được nhóm cung cấp. Mỗi tài khoản có phạm vi truy cập riêng.</p></div>
    </div><footer>MedEquip <span>·</span> Quản lý Thiết bị Y tế</footer></section>
  </main>;
}
