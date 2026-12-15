-- Fictional presentation dataset, loaded once, inside the initial demo seed transaction.
UPDATE departments SET code='HSTC', name='Khoa Hồi sức tích cực' WHERE code='KHOA-A';
UPDATE departments SET code='CC', name='Khoa Cấp cứu' WHERE code='KHOA-B';
INSERT INTO departments(code,name) VALUES
  ('TM','Khoa Tim mạch'), ('CDHA','Khoa Chẩn đoán hình ảnh'),
  ('GMHS','Khoa Gây mê hồi sức'), ('XN','Khoa Xét nghiệm');

UPDATE equipment_categories SET code='THEODOI', name='Theo dõi chức năng' WHERE code='CAT-DEMO';
INSERT INTO equipment_categories(code,name) VALUES
  ('HOTRO','Hỗ trợ điều trị'), ('HINHANH','Chẩn đoán hình ảnh'), ('XETNGHIEM','Phân tích xét nghiệm');
UPDATE devices SET code='MON',name='Máy theo dõi người bệnh' WHERE code='DEV-DEMO';
INSERT INTO devices(code,name,category_id)
SELECT t.code,t.name,c.id FROM (VALUES
  ('VENT','Máy thở','HOTRO'), ('SYR','Bơm tiêm điện','HOTRO'),
  ('DEF','Máy sốc điện','HOTRO'), ('ECG','Máy điện tim','THEODOI'),
  ('HOL','Máy ghi điện tim Holter','THEODOI'), ('US','Máy siêu âm','HINHANH'),
  ('XR','Máy X-quang kỹ thuật số','HINHANH'), ('CT','Máy chụp cắt lớp vi tính','HINHANH'),
  ('ANES','Máy gây mê kèm thở','HOTRO'), ('HEM','Máy phân tích huyết học','XETNGHIEM'),
  ('BIO','Máy phân tích sinh hóa','XETNGHIEM'), ('CENT','Máy ly tâm','XETNGHIEM')
) AS t(code,name,category) JOIN equipment_categories c ON c.code=t.category;
UPDATE providers SET code='NCC-AT',name='Thiết bị y tế An Tín' WHERE code='NCC-DEMO';
UPDATE users SET display_name=CASE username
  WHEN 'admin' THEN 'Quản trị hệ thống' WHEN 'manager' THEN 'Quản lý trang thiết bị'
  WHEN 'staff' THEN 'Nhân viên khoa Hồi sức tích cực' WHEN 'technician' THEN 'Kỹ thuật viên thiết bị' END
WHERE username IN ('admin','manager','staff','technician');

-- The first two monitors are already linked to their wards by the core seed.
UPDATE equipments e SET code=d.code||'-MON-01', title='Máy theo dõi người bệnh số 01'
FROM departments d WHERE d.id=e.department_id AND e.code IN ('EQ-DEMO-A','EQ-DEMO-B');
WITH allocation(ward,device,working,spare,broken,repairing) AS (VALUES
  ('HSTC','MON',6,1,1,0), ('HSTC','VENT',4,0,1,1), ('HSTC','SYR',8,2,0,0),
  ('CC','MON',4,0,0,1), ('CC','DEF',2,0,0,0), ('CC','VENT',1,0,1,0),
  ('TM','ECG',3,1,0,0), ('TM','HOL',0,0,1,0), ('TM','US',2,0,0,0),
  ('CDHA','US',3,0,0,1), ('CDHA','XR',2,0,0,0), ('CDHA','CT',1,0,0,0),
  ('GMHS','ANES',3,0,0,1), ('GMHS','MON',4,1,0,0), ('GMHS','SYR',4,0,0,0),
  ('XN','HEM',2,0,0,0), ('XN','BIO',2,0,1,0), ('XN','CENT',3,1,0,0)
)
INSERT INTO equipments(code,title,department_id,device_id,status)
SELECT d.code||'-'||v.code||'-'||lpad(n::text,2,'0'), v.name||' số '||lpad(n::text,2,'0'), d.id,v.id,
  CASE WHEN n<=a.working THEN 'DANG_SU_DUNG' WHEN n<=a.working+a.spare THEN 'CHUA_SU_DUNG'
       WHEN n<=a.working+a.spare+a.broken THEN 'HONG' ELSE 'BAO_TRI' END
FROM allocation a JOIN departments d ON d.code=a.ward JOIN devices v ON v.code=a.device
CROSS JOIN LATERAL generate_series(1,a.working+a.spare+a.broken+a.repairing) n
WHERE NOT (a.ward IN ('HSTC','CC') AND a.device='MON' AND n=1);

INSERT INTO repair_requests(equipment_id,requested_by_user_id,request_date,issue_description,priority,status,version)
SELECT e.id,u.id,now()-interval '2 days',
  CASE v.code WHEN 'MON' THEN 'Màn hình theo dõi chập chờn khi bật máy.'
              WHEN 'VENT' THEN 'Máy báo lỗi khi chạy tự kiểm tra trước sử dụng.'
              WHEN 'HOL' THEN 'Bộ ghi không lưu được tín hiệu trong lần kiểm tra đầu ca.'
              WHEN 'US' THEN 'Đầu dò mất tín hiệu trong lần kiểm tra đầu ca.'
              WHEN 'ANES' THEN 'Máy báo lỗi ở bước kiểm tra hệ thống khí.'
              ELSE 'Thiết bị báo lỗi ở bước kiểm tra mẫu chuẩn.' END,
  CASE WHEN v.code='VENT' THEN 'CAO' ELSE 'TRUNG_BINH' END,
  CASE WHEN e.status='HONG' THEN 'CHO_XU_LY' ELSE 'DANG_SUA' END,
  CASE WHEN e.status='HONG' THEN 0 ELSE 1 END
FROM equipments e JOIN devices v ON v.id=e.device_id JOIN departments d ON d.id=e.department_id
JOIN users u ON u.username=CASE WHEN d.code='HSTC' THEN 'staff' ELSE 'manager' END
WHERE e.status IN ('HONG','BAO_TRI');
INSERT INTO repairs(repair_request_id,equipment_id,performed_by_user_id,start_date)
SELECT r.id,r.equipment_id,u.id,now()-interval '1 day'
FROM repair_requests r CROSS JOIN users u WHERE r.status='DANG_SUA' AND u.username='technician';

-- Amounts and quantities illustrate the workflow. They are not supplier quotes.
INSERT INTO procurement_requests(department_id,requested_by_user_id,title,estimated_cost,request_date,status,device_id,requested_quantity)
SELECT d.id,u.id,p.title,p.cost,current_date-p.days_ago,'CHO_THAM_DINH',v.id,p.qty
FROM (VALUES
  ('HSTC','staff','VENT','Bổ sung máy thở cho khu hồi sức',1,480000000,4),
  ('HSTC','staff','SYR','Bổ sung bơm tiêm điện cho hai buồng điều trị',4,72000000,2),
  ('TM','admin','HOL','Trang bị máy ghi điện tim Holter cho phòng thăm dò chức năng',2,96000000,3),
  ('CC','admin','DEF','Bổ sung máy sốc điện cho khu tiếp nhận cấp cứu',1,118000000,1)
) AS p(ward,requester,device,title,qty,cost,days_ago)
JOIN departments d ON d.code=p.ward JOIN devices v ON v.code=p.device JOIN users u ON u.username=p.requester;

INSERT INTO units(name) VALUES ('Hộp'),('Cuộn'),('Bộ');
INSERT INTO supply_categories(code,name,unit_id)
SELECT s.code,s.name,u.id FROM (VALUES
  ('GLO','Găng tay khám không bột','Hộp'), ('ECGP','Giấy ghi điện tim','Cuộn'),
  ('INF','Dây truyền dịch','Bộ')
) AS s(code,name,unit_name) JOIN units u ON u.name=s.unit_name;
INSERT INTO supplies_inventory(supply_category_id,quantity_in_stock,min_required_quantity)
SELECT c.id,s.qty,s.minimum FROM (VALUES ('GLO',80,30),('ECGP',18,20),('INF',240,100))
  AS s(code,qty,minimum) JOIN supply_categories c ON c.code=s.code;
INSERT INTO stock_movements(supply_category_id,kind,quantity,balance_after,provider_id,reference,performed_by_user_id)
SELECT i.supply_category_id,'RECEIPT',i.quantity_in_stock,i.quantity_in_stock,p.id,'Phiếu nhập kho đầu kỳ',u.id
FROM supplies_inventory i CROSS JOIN providers p CROSS JOIN users u WHERE p.code='NCC-AT' AND u.username='manager';
INSERT INTO stock_lots(supply_category_id,lot_number,expiry_date,remaining)
SELECT c.id,c.code||'-01',current_date+365,i.quantity_in_stock
FROM supplies_inventory i JOIN supply_categories c ON c.id=i.supply_category_id;
INSERT INTO stock_movement_lots(movement_id,lot_id,quantity)
SELECT m.id,l.id,m.quantity FROM stock_movements m JOIN stock_lots l ON l.supply_category_id=m.supply_category_id;
