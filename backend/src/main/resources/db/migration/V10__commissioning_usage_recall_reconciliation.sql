-- Legacy assets remain in their original state. Only new registrations have a handover.
CREATE TABLE equipment_commissioning (
    equipment_id INTEGER PRIMARY KEY REFERENCES equipments(id),
    registered_by INTEGER NOT NULL REFERENCES users(id),
    registered_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    stage VARCHAR(24) NOT NULL CHECK(stage IN ('CHO_NGHIEM_THU','CAN_BO_SUNG','CHO_BAN_GIAO','DA_NHAN')),
    inspection_required BOOLEAN,
    inspection_id INTEGER REFERENCES equipment_inspections(id),
    reference VARCHAR(120),
    review_note VARCHAR(500),
    reviewed_by INTEGER REFERENCES users(id),
    reviewed_at TIMESTAMPTZ,
    received_by INTEGER REFERENCES users(id),
    received_at TIMESTAMPTZ,
    receipt_note VARCHAR(500),
    CHECK (reviewed_by IS DISTINCT FROM registered_by),
    CHECK ((stage='DA_NHAN')=(received_at IS NOT NULL AND received_by IS NOT NULL))
);

CREATE TABLE equipment_usage (
    equipment_id INTEGER NOT NULL REFERENCES equipments(id),
    department_id INTEGER NOT NULL REFERENCES departments(id),
    used_on DATE NOT NULL,
    planned_hours NUMERIC(4,2) NOT NULL CHECK(planned_hours>0 AND planned_hours<=24),
    used_hours NUMERIC(4,2) NOT NULL CHECK(used_hours>=0 AND used_hours<=24),
    recorded_by INTEGER NOT NULL REFERENCES users(id),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY(equipment_id, used_on)
);
CREATE INDEX idx_usage_period ON equipment_usage(used_on,department_id);

-- Historical repair invoices cannot safely be attributed to today's department.
ALTER TABLE repairs ADD COLUMN cost_department_id INTEGER REFERENCES departments(id);

ALTER TABLE stock_lots
    ADD COLUMN recalled_by INTEGER REFERENCES users(id),
    ADD COLUMN recalled_at TIMESTAMPTZ,
    ADD COLUMN recall_reason VARCHAR(500),
    ADD COLUMN recall_reference VARCHAR(120),
    ADD CONSTRAINT ck_recall_fields CHECK(num_nonnulls(recalled_at,recalled_by,recall_reason,recall_reference) IN (0,4));

-- Returned units remain in quarantine, never added back to available stock.
CREATE TABLE stock_recall_responses (
    movement_lot_id INTEGER PRIMARY KEY REFERENCES stock_movement_lots(id),
    returned INTEGER NOT NULL CHECK(returned>=0),
    not_returned INTEGER NOT NULL CHECK(not_returned>=0),
    note VARCHAR(500) NOT NULL,
    recorded_by INTEGER NOT NULL REFERENCES users(id),
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE inventory_resolutions (
    item_id INTEGER PRIMARY KEY REFERENCES inventory_items(id),
    outcome VARCHAR(40) NOT NULL CHECK(outcome IN ('DA_DOI_CHIEU','DA_DIEU_CHUYEN','DA_BAO_HONG','DA_LAP_BIEN_BAN')),
    reference VARCHAR(120) NOT NULL,
    note VARCHAR(500) NOT NULL,
    resolved_by INTEGER NOT NULL REFERENCES users(id),
    resolved_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
