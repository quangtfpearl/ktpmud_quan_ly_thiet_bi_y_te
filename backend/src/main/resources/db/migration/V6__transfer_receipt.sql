-- DA_DUYET on an older ticket already moved the asset. Leave that history intact.
ALTER TABLE equipment_transfers DROP CONSTRAINT ck_transfer_workflow;
ALTER TABLE equipment_transfers ADD CONSTRAINT ck_transfer_workflow CHECK
    (status IN ('CHO_DUYET','DA_DUYET','TU_CHOI','DA_HUY','CHO_NHAN','DA_NHAN','TU_CHOI_NHAN')) NOT VALID;
ALTER TABLE equipment_transfers
    ADD COLUMN receipt_actor_id INTEGER REFERENCES users(id),
    ADD COLUMN receipt_at TIMESTAMPTZ,
    ADD COLUMN receipt_note VARCHAR(500);
DROP INDEX uq_pending_transfer;
CREATE UNIQUE INDEX uq_pending_transfer ON equipment_transfers(equipment_id) WHERE status IN ('CHO_DUYET','CHO_NHAN');

INSERT INTO permissions(name) VALUES ('ASSET_RECEIVE') ON CONFLICT DO NOTHING;
INSERT INTO role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM roles r CROSS JOIN permissions p
WHERE p.name='ASSET_RECEIVE' AND r.name IN ('ADMIN','DEPARTMENT_STAFF')
ON CONFLICT DO NOTHING;
