ALTER TABLE procurement_requests
    ADD COLUMN device_id BIGINT REFERENCES devices(id),
    ADD COLUMN requested_quantity INTEGER,
    ADD CONSTRAINT ck_procurement_device_quantity CHECK (
        (device_id IS NULL AND requested_quantity IS NULL) OR
        (device_id IS NOT NULL AND requested_quantity IS NOT NULL AND requested_quantity > 0)
    );
CREATE INDEX ix_procurement_pending_department ON procurement_requests(department_id, id)
    WHERE status = 'CHO_DUYET';
