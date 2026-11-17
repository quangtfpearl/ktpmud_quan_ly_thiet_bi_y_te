import { useState, type FormEvent } from 'react';
import { api } from '../../lib/api';
import type { Catalogs, Equipment, Named } from '../../lib/types';
import { ErrorNotice, Modal } from '../../components/UI';

export function EquipmentForm({ equipment, departments, catalogs, onClose, onSaved }: {
  equipment?: Equipment; departments: Named[]; catalogs: Catalogs; onClose: () => void; onSaved: () => void;
}) {
  const [error, setError] = useState<unknown>();
  const [busy, setBusy] = useState(false);
  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget); setError(undefined); setBusy(true);
    const val = (key: string) => String(form.get(key) || '').trim();
    const number = (key: string) => val(key) === '' ? null : Number(val(key));
    const body = {
      code: val('code'), title: val('title'), departmentId: number('departmentId'), deviceId: number('deviceId'),
      model: val('model') || null, serial: val('serial') || null, manufacturer: val('manufacturer') || null,
      origin: val('origin') || null, riskLevel: val('riskLevel') || null, unitId: number('unitId'), providerId: number('providerId'),
      importPrice: number('importPrice'), assetType: val('assetType')||null, qrCode: val('qrCode')||null,
      firstValue: number('firstValue'), presentValue: number('presentValue'),
      projectId: number('projectId'), version: equipment?.version ?? null,
    };
    try { await api(`/equipments${equipment ? `/${equipment.id}` : ''}`, { method: equipment ? 'PUT' : 'POST', body }); onSaved(); }
    catch (e) { setError(e); setBusy(false); }
  }
  function select(name: string, label: string, options: Named[], value?: number | null, required = false) {
    return <label>{label}{required && ' *'}<select name={name} required={required} defaultValue={value ?? ''}><option value="">Chọn {label.toLowerCase()}</option>{value&&!options.some(o=>o.id===value)&&<option value={value}>{name==='providerId'?'Nhà cung cấp đã ngừng hoạt động':'Giá trị đang lưu'}</option>}{options.map(o => <option key={o.id} value={o.id}>{o.name}</option>)}</select></label>;
  }
  return <Modal title={equipment ? 'Chỉnh sửa hồ sơ' : 'Thêm thiết bị'} subtitle="Các trường có dấu * là bắt buộc." onClose={() => { if (!busy) onClose(); }} wide>
    <form onSubmit={submit}><div className="modal-body"><ErrorNotice error={error}/><div className="form-grid">
      <label>Mã thiết bị *<input name="code" required maxLength={50} defaultValue={equipment?.code} readOnly={!!equipment} placeholder="VD: TB-003"/></label>
      <label>Tên thiết bị *<input name="title" required maxLength={255} defaultValue={equipment?.title} placeholder="VD: Máy theo dõi bệnh nhân"/></label>
      {equipment ? <label>Khoa/phòng<input readOnly value={equipment.departmentName}/><input type="hidden" name="departmentId" value={equipment.departmentId}/></label> : select('departmentId', 'Khoa/phòng', departments, undefined, true)}
      {select('deviceId', 'Loại thiết bị', catalogs.deviceTypes, equipment?.deviceId, true)}
      <label>Model<input name="model" maxLength={255} defaultValue={equipment?.model ?? ''}/></label>
      <label>Số serial<input name="serial" maxLength={255} defaultValue={equipment?.serial ?? ''}/></label>
      <label>Hãng sản xuất<input name="manufacturer" maxLength={255} defaultValue={equipment?.manufacturer ?? ''}/></label>
      <label>Xuất xứ<input name="origin" maxLength={255} defaultValue={equipment?.origin ?? ''}/></label>
      {select('unitId', 'Đơn vị tính', catalogs.units, equipment?.unitId)}
      {select('providerId', 'Nhà cung cấp', catalogs.providers, equipment?.providerId)}
      {select('projectId', 'Dự án / gói thầu', catalogs.projects||[], equipment?.projectId)}
      <label>Loại tài sản<input name="assetType" maxLength={255} defaultValue={equipment?.assetType??''}/></label>
      <label>Mã QR / mã tra cứu<input name="qrCode" maxLength={255} defaultValue={equipment?.qrCode??''}/></label>
      <label>Nguyên giá (VNĐ)<input name="firstValue" type="number" min="0" max="9999999999999.99" step="0.01" defaultValue={equipment?.firstValue??''}/></label>
      <label>Giá trị hiện tại (VNĐ)<input name="presentValue" type="number" min="0" max="9999999999999.99" step="0.01" defaultValue={equipment?.presentValue??''}/></label>
      <label>Phân loại rủi ro<select name="riskLevel" defaultValue={equipment?.riskLevel ?? ''}><option value="">Chưa phân loại</option>{['A','B','C','D'].map(r => <option key={r} value={`LOAI_${r}`}>Loại {r}</option>)}</select></label>
      <label>Giá nhập (VNĐ)<input name="importPrice" type="number" min="0" max="9999999999999.99" step="0.01" defaultValue={equipment?.importPrice ?? ''}/></label>
    </div>{equipment && <p className="form-hint">Mã thiết bị được giữ cố định. Chuyển khoa qua mục Nghiệp vụ tài sản → Điều chuyển.</p>}</div>
      <div className="modal-actions"><button type="button" className="button secondary" disabled={busy} onClick={onClose}>Hủy</button><button className="button primary" disabled={busy}>{busy ? 'Đang lưu…' : 'Lưu hồ sơ'}</button></div>
    </form>
  </Modal>;
}
