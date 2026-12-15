import { useEffect, useRef, useState } from 'react';
import { api } from '../../lib/api';
import { ErrorNotice, Icon, Loading } from '../../components/UI';
import './equipment-charts.css';

const states = [
  { key: 'inUse', label: 'Đang sử dụng' },
  { key: 'suspended', label: 'Tạm ngừng sử dụng' },
  { key: 'unused', label: 'Chưa sử dụng' },
  { key: 'broken', label: 'Báo hỏng' },
  { key: 'maintenance', label: 'Bảo trì / sửa chữa' },
] as const;
type Counts = Record<typeof states[number]['key'], number>;
type Row = Counts & { departmentId: number; departmentName: string; deviceId: number | null; deviceName: string | null };
type Ward = { id: number; name: string; devices: Row[]; counts: Counts };
const total = (counts: Counts) => counts.inUse + counts.unused + counts.broken + counts.maintenance + counts.suspended;
const percent = new Intl.NumberFormat('vi-VN', { style: 'percent', maximumFractionDigits: 1 });

function EquipmentTotals({rows}: {rows: Row[]}) {
  const sum = (key: keyof Counts) => rows.reduce((n,row) => n + row[key],0);
  const cards = [
    {label:'Tổng máy chưa thanh lý', count:rows.reduce((n,row) => n + total(row),0), icon:'equipment', color:'teal'},
    {label:'Đang sử dụng', count:sum('inUse'), icon:'check', color:'green'},
    {label:'Tạm ngừng sử dụng', count:sum('suspended'), icon:'alert', color:'purple'},
    {label:'Thiết bị báo hỏng', count:sum('broken'), icon:'alert', color:'red'},
    {label:'Bảo trì / sửa chữa', count:sum('maintenance'), icon:'wrench', color:'amber'},
  ];
  return <div className="stats-grid equipment-totals">{cards.map(card =>
    <article className="stat-card" key={card.label}>
      <div><span>{card.label}</span><span className={'stat-icon '+card.color}><Icon name={card.icon}/></span></div>
      <strong>{card.count.toLocaleString('vi-VN')}</strong>
      {card.icon==='equipment' && <small>Gồm {sum('unused')} máy chưa sử dụng</small>}
    </article>
  )}</div>;
}

function byDepartment(rows: Row[], device: string) {
  const wards = new Map<number, Ward>();
  for (const row of rows) {
    let ward = wards.get(row.departmentId);
    if (!ward) {
      ward = { id: row.departmentId, name: row.departmentName, devices: [], counts: { inUse: 0, unused: 0, broken: 0, maintenance: 0, suspended: 0 } };
      wards.set(ward.id, ward);
    }
    if (row.deviceId === null) continue;
    ward.devices.push(row);
    if (!device || String(row.deviceId) === device) {
      for (const { key } of states) ward.counts[key] += row[key];
    }
  }
  return [...wards.values()].sort((a,b) => total(b.counts) - total(a.counts) || a.name.localeCompare(b.name, 'vi'));
}

function Bar({ counts, scale }: { counts: Counts; scale: number }) {
  return <span className="eq-track" aria-hidden="true">{states.map(({key}) =>
    <span className={'eq-' + key} key={key} style={{width: (scale ? counts[key] / scale * 100 : 0) + '%'}}/>
  )}</span>;
}

function Breakdown({ counts, showPercent = false }: { counts: Counts; showPercent?: boolean }) {
  const sum = total(counts);
  return <span className="eq-breakdown">{states.filter(({key}) => counts[key] > 0).map(({key,label}) =>
    <span key={key}><i className={'eq-' + key} aria-hidden="true"/>{label} <b>{counts[key]}</b>
      {showPercent && ' (' + percent.format(counts[key] / sum) + ')'}</span>
  )}</span>;
}

export function EquipmentStatusCharts({revision, wardView}: {revision: number; wardView: boolean}) {
  const [rows, setRows] = useState<Row[]>();
  const [error, setError] = useState<unknown>();
  const [device, setDevice] = useState('');
  const [wardId, setWardId] = useState<number>();
  const detail = useRef<HTMLElement>(null);
  useEffect(() => {
    let active = true;
    setRows(undefined);
    setError(undefined);
    api<{rows: Row[]}>('/equipments/status-by-department')
      .then(result => { if (active) setRows(result.rows); })
      .catch(e => { if (active) setError(e); });
    return () => { active = false; };
  }, [revision]);

  const types = new Map<number,string>();
  for (const row of rows ?? []) if (row.deviceId !== null && row.deviceName !== null) types.set(row.deviceId, row.deviceName);
  const filter = types.has(Number(device)) ? device : '';
  const wards = byDepartment(rows ?? [], filter);
  const selected = wards.find(w => w.id === wardId) ?? wards[0];
  const devices = [...(selected?.devices ?? [])].sort((a,b) => total(b) - total(a));
  function chooseWard(id: number) {
    setWardId(id);
    if (window.matchMedia('(max-width: 800px)').matches) detail.current?.scrollIntoView({block: 'start'});
  }
  return <>
    {!wardView && rows && <EquipmentTotals rows={rows}/>}
    <section className="panel eq-charts" aria-labelledby="eq-status-title">
    <h2 id="eq-status-title">{wardView ? 'Thiết bị tại khoa công tác' : 'Tình trạng thiết bị theo khoa'}</h2>
    <p className="eq-note">Số máy theo trạng thái hiện tại, đã loại trừ thiết bị thanh lý.</p>
    {error ? <ErrorNotice error={error}/> : !rows ? <Loading/> : !selected ? <p>Chưa có khoa trong phạm vi truy cập.</p> :
      <div className={wardView ? 'eq-ward-detail' : 'eq-columns'}>
        {wardView && wards.length > 1 && <label className="eq-filter">Khoa công tác
          <select value={selected.id} onChange={e => setWardId(Number(e.target.value))}>
            {wards.map(w => <option key={w.id} value={w.id}>{w.name}</option>)}
          </select></label>}
        {!wardView && <section aria-label="So sánh các khoa">
          <h3>So sánh các khoa</h3>
          <label className="eq-filter">Loại thiết bị
            <select value={filter} onChange={e => { setDevice(e.target.value); setWardId(undefined); }}>
              <option value="">Tất cả loại thiết bị</option>
              {[...types].sort((a,b) => a[1].localeCompare(b[1], 'vi')).map(([id,name]) => <option key={id} value={id}>{name}</option>)}
            </select>
          </label>
          <p className="eq-note">Chọn một khoa để xem chi tiết.</p>
          <div className="eq-ward-list">{wards.map(w =>
            <button type="button" key={w.id} aria-pressed={w.id === selected.id} aria-controls="eq-ward-detail" onClick={() => chooseWard(w.id)}>
              <span className="eq-row-title"><strong>{w.name}</strong><b>{total(w.counts)} máy</b></span>
              <Bar counts={w.counts} scale={total(wards[0].counts)}/>
              <Breakdown counts={w.counts}/>
            </button>
          )}</div>
        </section>}
        <section id="eq-ward-detail" ref={detail} aria-labelledby="eq-detail-title">
          <h3 id="eq-detail-title">{selected.name}</h3>
          <p className="eq-note">{wardView && <strong>{total(selected.counts)} máy · </strong>}Tỷ lệ tính trên tổng số máy của từng loại.</p>
          {!devices.length ? <p>Khoa chưa có thiết bị hoặc đã thanh lý toàn bộ.</p> :
            <div className="eq-devices">{devices.map(row =>
              <article key={row.deviceId}>
                <div className="eq-row-title"><strong>{row.deviceName}</strong><b>{total(row)} máy</b></div>
                <Bar counts={row} scale={total(row)}/>
                <Breakdown counts={row} showPercent/>
              </article>
            )}</div>}
        </section>
      </div>}
  </section></>;
}
