-- Preserve the underlying repair state. Closing all inspection findings removes
-- the hold without putting a broken, unused or retired machine into service.
CREATE VIEW equipment_operations AS
SELECT e.id, e.code, e.qr_code, e.title, e.model, e.serial, e.asset_type,
       e.manufacturer, e.origin, e.import_price, e.first_value, e.present_value,
       e.risk_level, e.department_id, e.device_id, e.unit_id, e.provider_id,
       e.project_id, e.created_at, e.updated_at, e.version,
       CASE WHEN e.status <> 'DA_THANH_LY' AND EXISTS (
           SELECT 1 FROM corrective_actions c WHERE c.equipment_id=e.id
             AND c.inspection_id IS NOT NULL AND c.resolved_at IS NULL
       ) THEN 'TAM_NGUNG' ELSE e.status END AS status
FROM equipments e;

ALTER TABLE repair_requests DROP CONSTRAINT ck_request_status;
ALTER TABLE repair_requests ADD CONSTRAINT ck_request_status CHECK (status IN (
    'CHO_XU_LY','DANG_SUA','CHO_NGHIEM_THU','CHO_BAN_GIAO','DA_XU_LY',
    'CHO_LINH_KIEN','CHO_DON_VI_NGOAI','CHO_TIEP_TUC','KHONG_THE_SUA'
));

-- Each completed attempt keeps its own disposition, actor and appointment.
ALTER TABLE repairs ADD COLUMN next_step VARCHAR(30)
    CHECK (next_step IN ('CHO_LINH_KIEN','CHO_DON_VI_NGOAI','CHO_TIEP_TUC','KHONG_THE_SUA')),
    ADD COLUMN follow_up_date DATE,
    ADD CONSTRAINT ck_repair_follow_up CHECK (
        (next_step IS NULL AND follow_up_date IS NULL) OR
        (next_step IS NOT NULL AND result_status IS NOT DISTINCT FROM 'CHUA_PHUC_HOI'
         AND (next_step <> 'KHONG_THE_SUA' OR follow_up_date IS NULL))
    );
