ALTER TABLE repair_requests DROP CONSTRAINT ck_request_status;
ALTER TABLE repair_requests ADD CONSTRAINT ck_request_status CHECK
    (status IN ('CHO_XU_LY','DANG_SUA','CHO_NGHIEM_THU','CHO_BAN_GIAO','DA_XU_LY'));

-- One request can return for another repair. Each finished attempt remains on file.
DROP INDEX uq_repair_request;
CREATE UNIQUE INDEX uq_repair_in_progress ON repairs(repair_request_id)
    WHERE repair_request_id IS NOT NULL AND completed_date IS NULL;
ALTER TABLE repairs
    ADD COLUMN completed_by_user_id INTEGER REFERENCES users(id),
    ADD COLUMN review_result VARCHAR(16) CHECK (review_result IN ('DAT','KHONG_DAT')),
    ADD COLUMN review_note VARCHAR(500),
    ADD COLUMN reviewed_by_user_id INTEGER REFERENCES users(id),
    ADD COLUMN reviewed_at TIMESTAMPTZ,
    ADD COLUMN received_by_user_id INTEGER REFERENCES users(id),
    ADD COLUMN received_at TIMESTAMPTZ;

INSERT INTO permissions(name) VALUES ('REPAIR_REVIEW'),('REPAIR_RECEIVE') ON CONFLICT DO NOTHING;
INSERT INTO role_permissions(role_id,permission_id)
SELECT r.id,p.id FROM roles r CROSS JOIN permissions p
WHERE (p.name='REPAIR_REVIEW' AND r.name IN ('ADMIN','EQUIPMENT_MANAGER'))
   OR (p.name='REPAIR_RECEIVE' AND r.name IN ('ADMIN','DEPARTMENT_STAFF'))
ON CONFLICT DO NOTHING;
