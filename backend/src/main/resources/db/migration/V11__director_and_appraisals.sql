-- Existing final decisions remain historical. Pending tickets have not been appraised.
INSERT INTO roles(name,description) VALUES ('DIRECTOR','Ban giám đốc') ON CONFLICT DO NOTHING;
INSERT INTO permissions(name) VALUES ('ASSET_DECIDE'),('USER_MANAGE'),('EQUIPMENT_READ'),('REPAIR_READ') ON CONFLICT DO NOTHING;
DELETE FROM role_permissions WHERE role_id IN (SELECT id FROM roles WHERE name IN ('ADMIN','DIRECTOR'));
INSERT INTO role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM roles r CROSS JOIN permissions p
WHERE (r.name='ADMIN' AND p.name='USER_MANAGE')
   OR (r.name='DIRECTOR' AND p.name IN ('ASSET_DECIDE','EQUIPMENT_READ','REPAIR_READ'));

ALTER TABLE procurement_requests DROP CONSTRAINT ck_procurement_workflow,
    ADD COLUMN appraised_by_user_id INTEGER REFERENCES users(id),
    ADD COLUMN appraised_at TIMESTAMPTZ,
    ADD COLUMN appraisal_note VARCHAR(500);
UPDATE procurement_requests SET status='CHO_THAM_DINH',version=version+1 WHERE status='CHO_DUYET';
ALTER TABLE procurement_requests ADD CONSTRAINT ck_procurement_workflow CHECK (
    status IN ('CHO_THAM_DINH','CHO_DUYET','DA_DUYET','TU_CHOI','DA_HUY')
    AND (status<>'CHO_DUYET' OR appraised_by_user_id IS NOT NULL)
    AND (num_nonnulls(appraised_by_user_id,appraised_at,appraisal_note) IN (0,3))
    AND (appraised_by_user_id IS NULL OR
         (appraised_by_user_id IS DISTINCT FROM requested_by_user_id
          AND appraised_by_user_id IS DISTINCT FROM decided_by_user_id))
) NOT VALID;

ALTER TABLE liquidations DROP CONSTRAINT ck_liquidation_workflow,
    ADD COLUMN appraised_by_user_id INTEGER REFERENCES users(id),
    ADD COLUMN appraised_at TIMESTAMPTZ,
    ADD COLUMN appraisal_note VARCHAR(500);
UPDATE liquidations SET status='CHO_THAM_DINH',version=version+1 WHERE status='CHO_DUYET';
ALTER TABLE liquidations ADD CONSTRAINT ck_liquidation_workflow CHECK (
    status IN ('CHO_THAM_DINH','CHO_DUYET','DA_DUYET','TU_CHOI','DA_HUY')
    AND (status<>'CHO_DUYET' OR appraised_by_user_id IS NOT NULL)
    AND (num_nonnulls(appraised_by_user_id,appraised_at,appraisal_note) IN (0,3))
    AND (appraised_by_user_id IS NULL OR
         (appraised_by_user_id IS DISTINCT FROM requested_by_user_id
          AND appraised_by_user_id IS DISTINCT FROM decided_by_user_id))
) NOT VALID;

DROP INDEX uq_pending_liquidation;
CREATE UNIQUE INDEX uq_pending_liquidation ON liquidations(equipment_id)
    WHERE status IN ('CHO_THAM_DINH','CHO_DUYET');
CREATE INDEX ix_appraisal_department ON procurement_requests(department_id,id)
    WHERE status='CHO_THAM_DINH';
