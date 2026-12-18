import { useEffect, useId, useLayoutEffect, useRef, useState } from 'react';
import { ErrorNotice } from '../../components/UI';
import { api, query } from '../../lib/api';
import type { Page } from '../../lib/types';
import type { Field, Row } from './schema';

type Props = {
  field: Field;
  value: unknown;
  onChange: (id: number | null) => void;
  disabled?: boolean;
};

function label(row: Row) {
  return [row.code || row.username, row.title || row.displayName || row.name].filter(Boolean).join(' · ');
}

export function EntitySelect({field, value, onChange, disabled}: Props) {
  const id = useId();
  const input = useRef<HTMLInputElement>(null);
  const list = useRef<HTMLDivElement>(null);
  const [open, setOpen] = useState(false);
  const [term, setTerm] = useState('');
  const [selected, setSelected] = useState<Row>();
  const [rows, setRows] = useState<Row[]>();
  const [active, setActive] = useState(-1);
  const [error, setError] = useState<unknown>();
  const equipment = field.type === 'equipment';
  const selectedId = Number(value) || null;

  // A saved record can be outside the first page of search results.
  useEffect(() => {
    if (!selectedId || selected?.id === selectedId) return;
    let live = true;
    async function loadCurrent(id: number) {
      if (equipment) return api<Row>('/equipments/' + id);
      // Only a saved department can have a preselected person. People are ordered by ID.
      for (let page = 0; live; page++) {
        const result = await api<Page<Row>>('/administration/people' + query({page, size: 50}));
        const person = result.items.find(row => row.id === id);
        if (person) return person;
        if (page + 1 >= result.totalPages || !result.items.length || result.items[result.items.length-1].id > id) break;
      }
      return {displayName: 'Tài khoản #' + id};
    }
    loadCurrent(selectedId)
      .then(row => { if (live) setSelected(row); })
      .catch(e => { if (live) setError(e); });
    return () => { live = false; };
  }, [equipment, selectedId, selected?.id]);

  useEffect(() => {
    if (!open) return;
    let live = true;
    setActive(-1);
    setRows(undefined);
    setError(undefined);
    const timer = window.setTimeout(() => {
      const path = equipment ? '/equipments' : '/administration/people';
      api<Page<Row>>(path + query({ q: term.trim(), size: 50 }))
        .then(page => { if (live) setRows(page.items); })
        .catch(e => { if (live) { setError(e); setRows([]); } });
    }, term ? 220 : 0);
    return () => { live = false; window.clearTimeout(timer); };
  }, [open, equipment, term]);

  // Keep the popup above clipped panels and inside the active modal.
  useLayoutEffect(() => {
    const popup = list.current;
    if (!open || !popup) return;
    function place() {
      const box = input.current!.getBoundingClientRect();
      const below = window.innerHeight - box.bottom;
      const above = below < 220 && box.top > below;
      Object.assign(popup!.style, {
        left: box.left + 'px', width: box.width + 'px',
        top: above ? 'auto' : box.bottom + 4 + 'px',
        bottom: above ? window.innerHeight - box.top + 4 + 'px' : 'auto',
        maxHeight: Math.min(260, (above ? box.top : below) - 12) + 'px',
      });
    }
    place();
    popup.showPopover();
    window.addEventListener('resize', place);
    window.addEventListener('scroll', place, true);
    return () => {
      window.removeEventListener('resize', place);
      window.removeEventListener('scroll', place, true);
      if (popup.isConnected) popup.hidePopover();
    };
  }, [open]);

  useEffect(() => {
    if (active >= 0) list.current?.children[active]?.scrollIntoView({block:'nearest'});
  }, [active]);

  function close() {
    setOpen(false);
    setActive(-1);
    setTerm('');
  }
  function choose(row: Row) {
    setSelected(row);
    onChange(row.id);
    close();
  }
  function search(text: string) {
    if (selectedId) onChange(null);
    setSelected(undefined);
    setTerm(text);
    setOpen(true);
  }
  const displayed = selectedId
    ? selected?.id === selectedId ? label(selected) : (equipment ? 'Thiết bị #' : 'Tài khoản #') + selectedId
    : term;

  return <div className="entity-select">
    <label htmlFor={id}>{field.label}{field.required && ' *'}</label>
    <div className="entity-control">
      <input id={id} ref={input} role="combobox" aria-label={field.label} autoComplete="off"
        aria-expanded={open} aria-controls={open ? id+'-list' : undefined} aria-autocomplete="list"
        aria-activedescendant={active >= 0 ? id+'-'+active : undefined}
        disabled={disabled} required={field.required} value={displayed}
        placeholder={equipment ? 'Tìm theo tên hoặc mã thiết bị…' : 'Tìm theo họ tên hoặc tài khoản…'}
        onFocus={e => { setOpen(true); e.target.select(); }}
        onClick={e => { setOpen(true); if (selectedId) e.currentTarget.select(); }}
        onBlur={close} onChange={e => search(e.target.value)}
        onKeyDown={e => {
          if (e.nativeEvent.isComposing) return;
          if (e.key === 'Escape' && open) { e.preventDefault(); close(); }
          if (e.key === 'ArrowDown' || e.key === 'ArrowUp') {
            e.preventDefault();
            if (!open) { setOpen(true); return; }
            if (rows?.length) setActive(i => e.key === 'ArrowDown'
              ? (i + 1) % rows.length : i <= 0 ? rows.length - 1 : i - 1);
          }
          if (e.key === 'Enter' && open) {
            e.preventDefault();
            const row = rows?.[active < 0 ? 0 : active];
            if (row) choose(row);
          }
        }}/>
      {!disabled && (displayed ?
        <button type="button" className="entity-clear" aria-label={'Xóa lựa chọn '+field.label.toLowerCase()}
          onMouseDown={e => e.preventDefault()} onClick={() => { input.current?.focus(); search(''); }}>×</button>
        : <span className="entity-arrow" aria-hidden="true"/>)}
    </div>
    {open && <div id={id+'-list'} ref={list} popover="manual" role="listbox" aria-label={field.label}
      className="entity-list" onMouseDown={e => e.preventDefault()}>
      {rows?.map((row, index) => <div id={id+'-'+index} key={row.id} role="option"
        aria-selected={row.id === selectedId} className={index===active ? 'active' : ''}
        onClick={() => choose(row)}>{label(row)}</div>)}
      {!rows?.length && <div role="status">{!rows ? 'Đang tìm…' : error ? 'Không tải được danh sách.' : 'Không tìm thấy kết quả.'}</div>}
    </div>}
    <ErrorNotice error={error}/>
  </div>;
}
