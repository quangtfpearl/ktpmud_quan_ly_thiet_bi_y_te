-- Additional synthetic history only for the six matching BV26 wards.
SET LOCAL TIME ZONE 'Asia/Ho_Chi_Minh';
CREATE TEMP TABLE sample_machines ON COMMIT DROP AS
SELECT e.id,substr(e.code,6) AS code,e.department_id,b.code AS ward, p.model, b.ratio, p.hours, p.adjustment, p.daily
FROM equipment_operations e JOIN departments d ON d.id=e.department_id JOIN devices v ON e.device_id=v.id
JOIN (VALUES ('HSTC',0.91),('CC',0.78),('TM',0.54),('CDHA',0.84),('GMHS',0.66),('XN',0.73)) b(code,ratio) ON d.code='BV26-'||b.code
JOIN (VALUES ('MON',24,0,true),('VENT',24,-0.03,true),('SYR',16,-0.04,true),('DEF',8,-0.35,true),
('ECG',8,0.06,false),('US',10,-0.03,false),('CT',16,0.03,true),('XR',12,0.00,true),('ANES',10,0.08,false),
('HEM',12,0.06,true),('BIO',12,0.12,true),('CENT',8,-0.07,false)) p(model,hours,adjustment,daily) ON v.code='BV26-'||p.model
WHERE e.status='DANG_SU_DUNG' AND e.code = d.code||'-'||p.model||'-'||right(e.code,2)
 AND (b.code,p.model, right(e.code,2)) IN (
    SELECT ward,device,lpad(n::text,2,'0') FROM (VALUES
       ('HSTC','MON',6),('HSTC','VENT',4),('HSTC','SYR',8),
       ('CC','MON',4),('CC','DEF',2),('CC','VENT',1),
       ('TM','ECG',3),('TM','US',2),
       ('CDHA','US',3),('CDHA','XR',2),('CDHA','CT',1),
       ('GMHS','ANES',3),('GMHS','MON',4),('GMHS','SYR',4),
       ('XN','HEM',2),('XN','BIO',2),('XN','CENT',3)
    ) a(ward,device,working) CROSS JOIN LATERAL generate_series(1,a.working) n
 )
 AND NOT EXISTS (SELECT 1 FROM equipment_commissioning a WHERE a.equipment_id=e.id)
 AND NOT EXISTS (SELECT 1 FROM equipment_transfers t WHERE t.equipment_id=e.id AND t.status='DA_NHAN')
 AND NOT EXISTS (SELECT 1 FROM repair_requests q WHERE q.equipment_id=e.id AND q.status<>'DA_XU_LY');
CREATE TEMP TABLE demo_cost ON COMMIT DROP AS
SELECT m.id,m.department_id,current_date-f.age AS work_day,f.amount, '[Mẫu 90N-261215] '||f.detail AS detail
FROM (VALUES
 ('HSTC-VENT-02',4,6800000,'Thay bộ cảm biến lưu lượng'),
 ('HSTC-MON-04',15,1450000,'Thay cáp tín hiệu'),
 ('HSTC-SYR-02',26,950000,'Thay cơ cấu đẩy'),
 ('HSTC-MON-02',51,2150000,'Thay mô-đun nguồn'),
 ('HSTC-VENT-01',74,5800000,'Thay cụm hiển thị'),
 ('CC-MON-01',3,1250000,'Thay đầu nối tín hiệu'),
 ('CC-VENT-01',18,3200000,'Thay bộ nguồn'),
 ('CC-MON-03',37,850000,'Thay bàn phím'),
 ('CC-MON-02',68,1900000,'Thay pin dự phòng'),
 ('TM-ECG-02',6,740000,'Thay cáp điện tim'),
 ('TM-US-01',24,2850000,'Sửa bo hiển thị'),
 ('TM-ECG-01',58,1200000,'Thay cụm in nhiệt'),
 ('CDHA-XR-01',2,4600000,'Khắc phục lỗi truyền ảnh'),
 ('CDHA-CT-01',13,18600000,'Sửa hệ thống làm mát'),
 ('CDHA-US-02',41,7200000,'Thay cổng kết nối đầu dò'),
 ('CDHA-XR-02',66,5900000,'Thay mô-đun giao tiếp'),
 ('CDHA-US-01',89,3700000,'Sửa bảng điều khiển'),
 ('GMHS-ANES-03',5,3700000,'Thay mô-đun hiển thị'),
 ('GMHS-SYR-04',22,850000,'Thay bàn phím'),
 ('GMHS-MON-03',47,1750000,'Thay cáp và đầu nối'),
 ('GMHS-ANES-01',83,4200000,'Thay bộ nguồn'),
 ('XN-BIO-01',1,2600000,'Thay cụm bơm'),
 ('XN-CENT-02',19,1650000,'Thay bộ điều tốc'),
 ('XN-HEM-02',33,3100000,'Thay cụm van'),
 ('XN-HEM-01',73,2250000,'Thay bộ đọc mã')
) f(code,age,amount,detail) JOIN sample_machines m ON m.code=f.code;
INSERT INTO repairs(equipment_id,cost_department_id,start_date,completed_date,repair_cost,repair_details,result_status)
SELECT id,department_id,work_day+time '08:15',work_day+time '16:30',amount,detail,'PHUC_HOI'
FROM demo_cost c WHERE NOT EXISTS (SELECT 1 FROM repairs r WHERE r.equipment_id=c.id AND (r.repair_details=c.detail OR r.completed_date::date=c.work_day))
ORDER BY work_day;
WITH days AS (
 SELECT m.*, current_date-n AS day,
 CASE WHEN m.daily OR extract(isodow FROM current_date-n)<6 THEN hours ELSE hours/2 END AS plan,
 (mod(abs(hashtext(m.code)::bigint),17)-8)/100.0 AS machine_bias,
 (mod(abs(hashtext(m.code||n::text)::bigint),25)-12)/100.0 AS variation,
 CASE WHEN n<15 THEN CASE ward WHEN 'TM' THEN -0.09 WHEN 'CC' THEN 0.085 WHEN 'HSTC' THEN 0.04 ELSE 0.02 END
 WHEN n>55 THEN CASE ward WHEN 'TM' THEN 0.10 WHEN 'XN' THEN -0.06 ELSE -0.03 END ELSE 0 END AS trend
 FROM sample_machines m CROSS JOIN generate_series(1,89) n
)
INSERT INTO equipment_usage(equipment_id,department_id,used_on,planned_hours,used_hours,recorded_by)
SELECT d.id,d.department_id,d.day,d.plan,
 CASE WHEN c.id IS NOT NULL THEN 0 ELSE least(24,greatest(0,round(4*d.plan*(ratio+adjustment+machine_bias+variation+trend))/4)) END,
 (SELECT id FROM users WHERE username='manager')
FROM days d LEFT JOIN demo_cost c ON c.id=d.id AND c.work_day=d.day
ON CONFLICT(equipment_id,used_on) DO NOTHING;
