-- All BV26 codes are reserved by new inserts in this transaction. A collision rolls back the batch.
INSERT INTO departments(code,name) VALUES
  ('BV26-HSTC','Khoa Hồi sức tích cực'), ('BV26-CC','Khoa Cấp cứu'),
  ('BV26-TM','Khoa Tim mạch'), ('BV26-CDHA','Khoa Chẩn đoán hình ảnh'),
  ('BV26-GMHS','Khoa Gây mê hồi sức'), ('BV26-XN','Khoa Xét nghiệm');
INSERT INTO department_users(department_id,user_id,started_on)
SELECT d.id,u.id,current_date FROM departments d CROSS JOIN users u
WHERE d.code='BV26-HSTC' AND u.username='staff';

INSERT INTO equipment_categories(code,name) VALUES
  ('BV26-THEODOI','Theo dõi chức năng'), ('BV26-HOTRO','Hỗ trợ điều trị'),
  ('BV26-HINHANH','Chẩn đoán hình ảnh'), ('BV26-XETNGHIEM','Phân tích xét nghiệm');
INSERT INTO devices(code,name,category_id)
SELECT 'BV26-'||t.code,t.name,c.id FROM (VALUES
  ('MON','Máy theo dõi người bệnh','THEODOI'), ('VENT','Máy thở','HOTRO'), ('SYR','Bơm tiêm điện','HOTRO'),
  ('DEF','Máy sốc điện','HOTRO'), ('ECG','Máy điện tim','THEODOI'),
  ('HOL','Máy ghi điện tim Holter','THEODOI'), ('US','Máy siêu âm','HINHANH'),
  ('XR','Máy X-quang kỹ thuật số','HINHANH'), ('CT','Máy chụp cắt lớp vi tính','HINHANH'),
  ('ANES','Máy gây mê kèm thở','HOTRO'), ('HEM','Máy phân tích huyết học','XETNGHIEM'),
  ('BIO','Máy phân tích sinh hóa','XETNGHIEM'), ('CENT','Máy ly tâm','XETNGHIEM')
) AS t(code,name,category) JOIN equipment_categories c ON c.code='BV26-'||t.category;
INSERT INTO providers(code,name,is_active) VALUES ('BV26-NCC-AT','Thiết bị y tế An Tín',true);

WITH allocation(ward,device,working,spare,broken,repairing) AS (VALUES
  ('HSTC','MON',6,1,1,0), ('HSTC','VENT',4,0,1,1), ('HSTC','SYR',8,2,0,0),
  ('CC','MON',4,0,0,1), ('CC','DEF',2,0,0,0), ('CC','VENT',1,0,1,0),
  ('TM','ECG',3,1,0,0), ('TM','HOL',0,0,1,0), ('TM','US',2,0,0,0),
  ('CDHA','US',3,0,0,1), ('CDHA','XR',2,0,0,0), ('CDHA','CT',1,0,0,0),
  ('GMHS','ANES',3,0,0,1), ('GMHS','MON',4,1,0,0), ('GMHS','SYR',4,0,0,0),
  ('XN','HEM',2,0,0,0), ('XN','BIO',2,0,1,0), ('XN','CENT',3,1,0,0)
)
INSERT INTO equipments(code,title,department_id,device_id,status)
SELECT d.code||'-'||a.device||'-'||lpad(n::text,2,'0'), v.name||' số '||lpad(n::text,2,'0'), d.id,v.id,
  CASE WHEN n<=a.working THEN 'DANG_SU_DUNG' WHEN n<=a.working+a.spare THEN 'CHUA_SU_DUNG'
       WHEN n<=a.working+a.spare+a.broken THEN 'HONG' ELSE 'BAO_TRI' END
FROM allocation a JOIN departments d ON d.code='BV26-'||a.ward JOIN devices v ON v.code='BV26-'||a.device
CROSS JOIN LATERAL generate_series(1,a.working+a.spare+a.broken+a.repairing) n;

INSERT INTO repair_requests(equipment_id,requested_by_user_id,request_date,issue_description,priority,status,version)
SELECT e.id,u.id,now()-interval '2 days',
  CASE substr(v.code,6) WHEN 'MON' THEN 'Màn hình theo dõi chập chờn khi bật máy.'
              WHEN 'VENT' THEN 'Máy báo lỗi khi chạy tự kiểm tra trước sử dụng.'
              WHEN 'HOL' THEN 'Bộ ghi không lưu được tín hiệu trong lần kiểm tra đầu ca.'
              WHEN 'US' THEN 'Đầu dò mất tín hiệu trong lần kiểm tra đầu ca.'
              WHEN 'ANES' THEN 'Máy báo lỗi ở bước kiểm tra hệ thống khí.'
              ELSE 'Thiết bị báo lỗi ở bước kiểm tra mẫu chuẩn.' END,
  CASE WHEN v.code='BV26-VENT' THEN 'CAO' ELSE 'TRUNG_BINH' END,
  CASE WHEN e.status='HONG' THEN 'CHO_XU_LY' ELSE 'DANG_SUA' END,
  CASE WHEN e.status='HONG' THEN 0 ELSE 1 END
FROM equipments e JOIN devices v ON v.id=e.device_id JOIN departments d ON d.id=e.department_id
JOIN users u ON u.username=CASE WHEN d.code='BV26-HSTC' THEN 'staff' ELSE 'manager' END
WHERE d.code IN ('BV26-HSTC','BV26-CC','BV26-TM','BV26-CDHA','BV26-GMHS','BV26-XN') AND e.status IN ('HONG','BAO_TRI');
INSERT INTO repairs(repair_request_id,equipment_id,performed_by_user_id,start_date)
SELECT r.id,r.equipment_id,u.id,now()-interval '1 day'
FROM repair_requests r JOIN equipments e ON e.id=r.equipment_id
JOIN departments d ON d.id=e.department_id CROSS JOIN users u
WHERE d.code IN ('BV26-HSTC','BV26-CC','BV26-TM','BV26-CDHA','BV26-GMHS','BV26-XN') AND r.status='DANG_SUA' AND u.username='technician';

INSERT INTO procurement_requests(department_id,requested_by_user_id,title,estimated_cost,request_date,status,device_id,requested_quantity)
SELECT d.id,u.id,p.title,p.cost,current_date-p.days_ago,'CHO_THAM_DINH',v.id,p.qty
FROM (VALUES
  ('HSTC','staff','VENT','Bổ sung máy thở cho khu hồi sức',1,480000000,4),
  ('HSTC','staff','SYR','Bổ sung bơm tiêm điện cho hai buồng điều trị',4,72000000,2),
  ('TM','admin','HOL','Trang bị máy ghi điện tim Holter cho phòng thăm dò chức năng',2,96000000,3),
  ('CC','admin','DEF','Bổ sung máy sốc điện cho khu tiếp nhận cấp cứu',1,118000000,1)
) AS p(ward,requester,device,title,qty,cost,days_ago)
JOIN departments d ON d.code='BV26-'||p.ward JOIN devices v ON v.code='BV26-'||p.device JOIN users u ON u.username=p.requester;

INSERT INTO units(name) VALUES ('Hộp'),('Cuộn'),('Bộ') ON CONFLICT(name) DO NOTHING;
INSERT INTO supply_categories(code,name,unit_id)
SELECT 'BV26-'||s.code,s.name,u.id FROM (VALUES
  ('GLO','Găng tay khám không bột','Hộp'), ('ECGP','Giấy ghi điện tim','Cuộn'),
  ('INF','Dây truyền dịch','Bộ')
) AS s(code,name,unit_name) JOIN units u ON u.name=s.unit_name;
INSERT INTO supplies_inventory(supply_category_id,quantity_in_stock,min_required_quantity)
SELECT c.id,s.qty,s.minimum FROM (VALUES ('GLO',80,30),('ECGP',18,20),('INF',240,100))
  AS s(code,qty,minimum) JOIN supply_categories c ON c.code='BV26-'||s.code;
INSERT INTO stock_movements(supply_category_id,kind,quantity,balance_after,provider_id,reference,performed_by_user_id)
SELECT i.supply_category_id,'RECEIPT',i.quantity_in_stock,i.quantity_in_stock,p.id,'Phiếu nhập kho đầu kỳ',u.id
FROM supplies_inventory i JOIN supply_categories c ON c.id=i.supply_category_id CROSS JOIN providers p CROSS JOIN users u
WHERE c.code IN ('BV26-GLO','BV26-ECGP','BV26-INF') AND p.code='BV26-NCC-AT' AND u.username='manager';
INSERT INTO stock_lots(supply_category_id,lot_number,expiry_date,remaining)
SELECT c.id,c.code||'-01',current_date+365,i.quantity_in_stock
FROM supplies_inventory i JOIN supply_categories c ON c.id=i.supply_category_id WHERE c.code IN ('BV26-GLO','BV26-ECGP','BV26-INF');
INSERT INTO stock_movement_lots(movement_id,lot_id,quantity)
SELECT m.id,l.id,m.quantity FROM stock_movements m JOIN stock_lots l ON l.supply_category_id=m.supply_category_id
JOIN supply_categories c ON c.id=m.supply_category_id WHERE c.code IN ('BV26-GLO','BV26-ECGP','BV26-INF');
