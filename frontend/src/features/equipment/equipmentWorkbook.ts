import ExcelJS from 'exceljs';
import { date, equipmentStatuses } from '../../lib/format';
import type { Catalogs, Equipment, Named } from '../../lib/types';

export type ReferenceData = Catalogs & { departments: Named[] };
type Field = {key: keyof Equipment; title: string; ref?: keyof ReferenceData; amount?: boolean; required?: boolean};
const columns: Field[] = [
  {key:'code',title:'Mã thiết bị',required:true},
  {key:'title',title:'Tên thiết bị',required:true},
  {key:'departmentId',title:'Khoa/phòng',ref:'departments',required:true},
  {key:'deviceId',title:'Loại thiết bị',ref:'deviceTypes',required:true},
  {key:'model',title:'Model'}, {key:'serial',title:'Serial'},
  {key:'manufacturer',title:'Hãng sản xuất'}, {key:'origin',title:'Xuất xứ'},
  {key:'assetType',title:'Loại tài sản'}, {key:'qrCode',title:'Mã QR'},
  {key:'riskLevel',title:'Phân loại rủi ro'}, {key:'unitId',title:'Đơn vị tính',ref:'units'},
  {key:'providerId',title:'Nhà cung cấp',ref:'providers'}, {key:'projectId',title:'Dự án',ref:'projects'},
  {key:'importPrice',title:'Giá nhập',amount:true}, {key:'firstValue',title:'Nguyên giá',amount:true},
  {key:'presentValue',title:'Giá trị hiện tại',amount:true}
];
const readOnly=['Trạng thái','Ngày xóa','Lý do xóa'];
export type PreviewRow={line:number; data:Record<string,string|number>; department:string; device:string};
export type Preview={rows:PreviewRow[]; errors:string[]};
function header(sheet:ExcelJS.Worksheet,titles:string[]) {
  const row=sheet.addRow(titles);
  row.height=26;
  row.eachCell((cell,n)=>{
    cell.fill={type:'pattern',pattern:'solid',fgColor:{argb:'FF116961'}};
    cell.font={bold:true,color:{argb:'FFFFFFFF'}};
    cell.alignment={vertical:'middle',indent:1};
    sheet.getColumn(n).width=[22,38,34,33][n-1]||24;
  });
  sheet.views=[{state:'frozen',ySplit:1}];
}
function label(item:Named) {return item.code ? item.code+' · '+item.name : item.name;}

export async function workbook(refs:ReferenceData, records?:Equipment[]) {
  const book=new ExcelJS.Workbook();
  const sheet=book.addWorksheet('Thiết bị');
  const extra=records?(records.some(e=>e.archivedAt)?readOnly:readOnly.slice(0,1)):[];
  header(sheet,[...columns.map(f=>f.title+(f.required?' *':'')),...extra]);
  columns.forEach((field,index)=>{
    const column=sheet.getColumn(index+1);
    column.numFmt=field.amount?'#,##0.00':'@';
  });
  if(records) {
    for(const machine of records) {
      const values=columns.map(field=>{
        const val=machine[field.key];
        if(val==null)return '';
        if(field.ref) {
          const item=refs[field.ref].find(x=>x.id===val);
          if(item)return label(item);
          return field.key==='departmentId'?machine.departmentName:field.key==='deviceId'?machine.deviceName:'#'+val;
        }
        return field.key==='riskLevel'?String(val).replace('LOAI_',''):val;
      });
      values.push(equipmentStatuses[machine.status]||machine.status);
      if(extra.length>1)values.push(machine.archivedAt?date(machine.archivedAt):'',machine.archiveReason||'');
      sheet.addRow(values);
    }
    sheet.autoFilter={from:{row:1,column:1},to:{row:records.length+1,column:columns.length+extra.length}};
  } else {
    const info=book.addWorksheet('Danh mục');
    const lists=columns.filter(c=>c.ref);
    header(info,lists.map(f=>f.title));
    lists.forEach((f,col)=>{
      info.getColumn(col+1).width=42;
      const items=refs[f.ref!];
      items.forEach((item,i)=>{info.getCell(i+2,col+1).value=label(item);});
      if(!items.length)return;
      const letter=info.getColumn(col+1).letter;
      const field=columns.indexOf(f)+1;
      const range="'Danh mục'!$"+letter+"$2:$"+letter+"$"+(items.length+1);
      for(let i=2;i<=501;i++)sheet.getCell(i,field).dataValidation={type:'list',allowBlank:true,formulae:[range]};
    });
    sheet.getCell('A1').note='Mỗi dòng một máy mới. Bắt buộc điền bốn cột có dấu *. Mã máy phải duy nhất.';
    sheet.getCell('K1').note='Điền A, B, C, D hoặc để trống.';
  }
  return book.xlsx.writeBuffer();
}
const normalize=(s:string)=>s.normalize('NFC').trim().toLocaleLowerCase('vi').replace(/\s+/g,' ');
function reference(value:string,items:Named[]) {
  const key=normalize(value);
  const matches=items.filter(item=>[item.name,item.code,label(item)].some(x=>x && normalize(x)===key));
  if(matches.length!==1)throw new Error(matches.length?'trùng tên, hãy chọn mã trong Danh mục':'không có trong danh mục');
  return matches[0];
}
function read(cell:ExcelJS.Cell) {
  const v=cell.value;
  if(v==null)return '';
  if(typeof v==='string'||typeof v==='number')return String(v).trim();
  if(typeof v==='object' && 'richText' in v)return cell.text.trim();
  throw new Error('chỉ nhận văn bản hoặc số, hãy dán giá trị thay cho công thức');
}
export async function preview(buffer:ArrayBuffer,refs:ReferenceData):Promise<Preview> {
  const book=new ExcelJS.Workbook();
  try {await book.xlsx.load(buffer);}
  catch {throw new Error('Không đọc được tệp. Hãy dùng tệp .xlsx hợp lệ, không đặt mật khẩu.');}
  const sheet=book.getWorksheet('Thiết bị')||book.worksheets[0];
  if(!sheet || !sheet.rowCount)throw new Error('Tệp chưa có dữ liệu.');
  const positions=new Map<Field,number>();
  const errors:string[]=[];
  sheet.getRow(1).eachCell((cell,index)=>{
    const name=normalize(cell.text.replace(/\s*\*$/,''));
    const field=columns.find(c=>normalize(c.title)===name);
    if(field && positions.has(field))errors.push('Cột lặp: '+field.title);
    if(field)positions.set(field,index);
    else if(name && !readOnly.some(t=>normalize(t)===name)) errors.push('Cột ngoài mẫu: '+cell.text);
  });
  for(const f of columns)if(f.required&&!positions.has(f))errors.push('Thiếu cột '+f.title);
  if(errors.length)return {rows:[],errors};
  const seen=new Set<string>();
  const rows:PreviewRow[]=[];
  let count=0;
  sheet.eachRow((row,line)=>{
    if(line===1 || !row.hasValues)return;
    if(++count>500)throw new Error('Mỗi lần nhập tối đa 500 máy. Hãy chia tệp thành các phần nhỏ hơn.');
    const item:PreviewRow={line,data:{},department:'',device:''};
    const before=errors.length;
    for(const [f,index] of positions) {
      try {
        const value=read(row.getCell(index));
        if(!value) {
          if(f.required)throw new Error('chưa nhập');
          continue;
        }
        if(f.ref) {
          const match=reference(value,refs[f.ref]);
          item.data[f.key]=match.id;
          if(f.key==='departmentId')item.department=match.name;
          if(f.key==='deviceId')item.device=match.name;
        } else if(f.amount) {
          if(!/^\d{1,13}([.,]\d{1,2})?$/.test(value))throw new Error('cần số không âm, tối đa 13 chữ số và 2 số thập phân');
          item.data[f.key]=Number(value.replace(',','.'));
        } else if(f.key==='riskLevel') {
          const risk=value.toUpperCase().replace(/^LOAI_|^LOẠI /,'');
          if(!/^[ABCD]$/.test(risk))throw new Error('chọn A, B, C hoặc D');
          item.data[f.key]='LOAI_'+risk;
        } else {
          if(value.length>(f.key==='code'?50:255))throw new Error('quá dài');
          if(f.key==='code') {
            if(seen.has(value))throw new Error('mã lặp trong tệp');
            seen.add(value);
          }
          item.data[f.key]=value;
        }
      } catch(error) {
        errors.push('Dòng '+line+' · '+f.title+' — '+(error as Error).message);
      }
    }
    if(before===errors.length)rows.push(item);
  });
  if(!count)errors.push('Chưa có máy nào trong bảng.');
  return {rows,errors};
}
