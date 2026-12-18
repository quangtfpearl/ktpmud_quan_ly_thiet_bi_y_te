-- Retain historic documents, asset values and all foreign keys.
DELETE FROM role_permissions WHERE permission_id IN
    (SELECT id FROM permissions WHERE name IN ('PROCUREMENT_REQUEST','ASSET_DECIDE'));
DELETE FROM permissions WHERE name IN ('PROCUREMENT_REQUEST','ASSET_DECIDE');

ALTER TABLE equipments
    ADD COLUMN archived_at TIMESTAMPTZ,
    ADD COLUMN archived_by INTEGER REFERENCES users(id),
    ADD COLUMN archive_reason VARCHAR(255),
    ADD CONSTRAINT ck_equipment_archive CHECK (
        (archived_at IS NULL AND archived_by IS NULL AND archive_reason IS NULL) OR
        (archived_at IS NOT NULL AND archived_by IS NOT NULL AND archive_reason IS NOT NULL AND btrim(archive_reason)<>'')
    );

CREATE OR REPLACE VIEW equipment_operations AS
SELECT e.id, e.code, e.qr_code, e.title, e.model, e.serial, e.asset_type,
       e.manufacturer, e.origin, e.import_price, e.first_value, e.present_value,
       e.risk_level, e.department_id, e.device_id, e.unit_id, e.provider_id,
       e.project_id, e.created_at, e.updated_at, e.version,
       CASE WHEN e.status <> 'DA_THANH_LY' AND EXISTS (
           SELECT 1 FROM corrective_actions c WHERE c.equipment_id=e.id
             AND c.inspection_id IS NOT NULL AND c.resolved_at IS NULL
       ) THEN 'TAM_NGUNG' ELSE e.status END AS status,
       e.archived_at, e.archived_by, e.archive_reason
FROM equipments e;
