CREATE TABLE IF NOT EXISTS users (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login                VARCHAR(50)  NOT NULL UNIQUE,
    full_name            VARCHAR(150) NOT NULL,
    email                VARCHAR(254) NOT NULL UNIQUE,
    password_hash        VARCHAR(100) NOT NULL,
    must_change_password BOOLEAN      NOT NULL DEFAULT TRUE,
    role                 VARCHAR(30)  NOT NULL,
    enabled              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT users_allowed_role_check CHECK (role IN (
        'ADMIN', 'SALES_MANAGER', 'PROCUREMENT_MANAGER', 'STOREKEEPER', 'PRODUCTION_MANAGER', 'DIRECTOR'
    ))
);

DO '
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND table_name = ''users''
          AND column_name = ''email''
          AND character_maximum_length = 150
    ) THEN
        ALTER TABLE users ALTER COLUMN email TYPE VARCHAR(254);
    END IF;
END';

CREATE TABLE IF NOT EXISTS refresh_sessions (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,

    CONSTRAINT refresh_sessions_expiry_check
    CHECK (expires_at > created_at)
);

CREATE INDEX IF NOT EXISTS refresh_sessions_user_id_idx
    ON refresh_sessions (user_id);

CREATE TABLE IF NOT EXISTS counterparties (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    party_type  VARCHAR(30)  NOT NULL CHECK (party_type IN ('INDIVIDUAL', 'LEGAL_ENTITY')),
    kind        VARCHAR(30)  NOT NULL CHECK (kind IN ('BUYER', 'SUPPLIER'))
);

CREATE TABLE IF NOT EXISTS catalog_items (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name      VARCHAR(150) NOT NULL,
    category  VARCHAR(30)  NOT NULL CHECK (category IN ('GREEN_COFFEE', 'ROASTED_COFFEE', 'PACKAGING', 'FINISHED_GOODS')),
    unit      VARCHAR(30)  NOT NULL
);

CREATE TABLE IF NOT EXISTS roast_degrees (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(150) NOT NULL,
    loss_percent  NUMERIC(5, 3) NOT NULL CHECK (loss_percent >= 0 AND loss_percent < 100)
);

CREATE UNIQUE INDEX IF NOT EXISTS roast_degrees_name_idx ON roast_degrees (lower(name));

CREATE TABLE IF NOT EXISTS packaging_specifications (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    finished_item_id   BIGINT         NOT NULL UNIQUE REFERENCES catalog_items(id),
    roasted_coffee_id  BIGINT         NOT NULL REFERENCES catalog_items(id),
    net_weight_kg      NUMERIC(15, 3) NOT NULL CHECK (net_weight_kg > 0),
    CHECK (finished_item_id <> roasted_coffee_id)
);

CREATE TABLE IF NOT EXISTS packaging_spec_materials (
    specification_id  BIGINT         NOT NULL REFERENCES packaging_specifications(id) ON DELETE CASCADE,
    item_id           BIGINT         NOT NULL REFERENCES catalog_items(id),
    quantity          NUMERIC(15, 3) NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (specification_id, item_id)
);

CREATE TABLE IF NOT EXISTS purchase_orders (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_id            BIGINT      NOT NULL REFERENCES counterparties(id),
    planned_delivery_date  DATE        NOT NULL,
    status                 VARCHAR(30) NOT NULL DEFAULT 'CREATED',
    created_by             BIGINT      REFERENCES users(id) ON DELETE SET NULL,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS purchase_order_lines (
    order_id  BIGINT         NOT NULL REFERENCES purchase_orders(id) ON DELETE CASCADE,
    item_id   BIGINT         NOT NULL REFERENCES catalog_items(id),
    quantity  NUMERIC(15, 3) NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, item_id)
);

ALTER TABLE purchase_order_lines
    ADD COLUMN IF NOT EXISTS fixed_unit_price NUMERIC(15, 3) CHECK (fixed_unit_price >= 0);

CREATE TABLE IF NOT EXISTS purchase_prices (
    supplier_id  BIGINT         NOT NULL REFERENCES counterparties(id),
    item_id      BIGINT         NOT NULL REFERENCES catalog_items(id),
    valid_from   DATE           NOT NULL,
    unit_price   NUMERIC(15, 3) NOT NULL CHECK (unit_price >= 0),
    PRIMARY KEY (supplier_id, item_id, valid_from)
);

CREATE TABLE IF NOT EXISTS purchase_receipts (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id  BIGINT NOT NULL REFERENCES purchase_orders(id),
    status    VARCHAR(30) NOT NULL DEFAULT 'DRAFT' CHECK (status IN ('DRAFT', 'POSTED', 'CANCELLED')),
    UNIQUE (id, order_id)
);

CREATE TABLE IF NOT EXISTS purchase_receipt_lines (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    receipt_id  BIGINT         NOT NULL,
    order_id    BIGINT         NOT NULL,
    item_id     BIGINT         NOT NULL,
    quantity    NUMERIC(15, 3) NOT NULL CHECK (quantity > 0),
    FOREIGN KEY (receipt_id, order_id) REFERENCES purchase_receipts(id, order_id) ON DELETE CASCADE,
    FOREIGN KEY (order_id, item_id) REFERENCES purchase_order_lines(order_id, item_id)
);

CREATE INDEX IF NOT EXISTS purchase_receipt_lines_order_item_idx
    ON purchase_receipt_lines (order_id, item_id);

CREATE OR REPLACE VIEW purchase_order_line_prices AS
SELECT l.order_id, l.item_id, l.quantity,
       CASE WHEN o.status = 'CREATED' THEN (
           SELECT p.unit_price
           FROM purchase_prices p
           WHERE p.supplier_id = o.supplier_id AND p.item_id = l.item_id
             AND p.valid_from <= (o.created_at AT TIME ZONE 'Europe/Moscow')::date
           ORDER BY p.valid_from DESC LIMIT 1
       ) ELSE l.fixed_unit_price END AS unit_price
FROM purchase_order_lines l JOIN purchase_orders o ON o.id = l.order_id;

CREATE TABLE IF NOT EXISTS stock_lots (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    item_id     BIGINT      NOT NULL REFERENCES catalog_items(id),
    lot_number  VARCHAR(80) NOT NULL,
    expires_on  DATE,
    UNIQUE (item_id, lot_number)
);

CREATE TABLE IF NOT EXISTS stock_movements (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    lot_id      BIGINT         NOT NULL REFERENCES stock_lots(id),
    location    VARCHAR(30)    NOT NULL CHECK (location IN ('RAW_MATERIAL_WAREHOUSE', 'PRODUCTION', 'FINISHED_GOODS_WAREHOUSE')),
    quantity    NUMERIC(15, 3) NOT NULL CHECK (quantity <> 0),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS stock_movements_location_lot_idx
    ON stock_movements (location, lot_id);

CREATE OR REPLACE VIEW stock_balances AS
SELECT lot_id, location, sum(quantity) AS quantity
FROM stock_movements
GROUP BY lot_id, location
HAVING sum(quantity) <> 0;

ALTER TABLE stock_lots ADD COLUMN IF NOT EXISTS origin VARCHAR(30);

ALTER TABLE stock_lots
    DROP CONSTRAINT IF EXISTS stock_lots_origin_check,
    ADD CONSTRAINT stock_lots_origin_check CHECK (origin IN ('PURCHASE_RECEIPT', 'ROASTING', 'PACKAGING'));

CREATE TABLE IF NOT EXISTS warehouse_operations (
    id               UUID        PRIMARY KEY,
    kind             VARCHAR(30) NOT NULL CHECK (kind IN ('PURCHASE_RECEIPT', 'PRODUCTION_TRANSFER', 'FINISHED_GOODS_RECEIPT')),
    request_payload  JSONB       NOT NULL,
    posted_by        BIGINT      REFERENCES users(id) ON DELETE SET NULL,
    posted_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE stock_movements
    ADD COLUMN IF NOT EXISTS operation_id UUID REFERENCES warehouse_operations(id);

CREATE UNIQUE INDEX IF NOT EXISTS stock_movements_operation_lot_location_idx
    ON stock_movements (operation_id, lot_id, location);

ALTER TABLE purchase_receipts
    ADD COLUMN IF NOT EXISTS operation_id UUID REFERENCES warehouse_operations(id);

CREATE UNIQUE INDEX IF NOT EXISTS purchase_receipts_operation_idx ON purchase_receipts (operation_id);

ALTER TABLE purchase_receipt_lines
    ADD COLUMN IF NOT EXISTS lot_id BIGINT REFERENCES stock_lots(id);

CREATE TABLE IF NOT EXISTS stock_reservations (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    lot_id       BIGINT         NOT NULL REFERENCES stock_lots(id),
    location     VARCHAR(30)    NOT NULL CHECK (location IN (
        'RAW_MATERIAL_WAREHOUSE', 'PRODUCTION', 'FINISHED_GOODS_WAREHOUSE'
    )),
    quantity     NUMERIC(15, 3) NOT NULL CHECK (quantity > 0),
    released_at  TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS stock_reservations_active_idx
    ON stock_reservations (lot_id, location) WHERE released_at IS NULL;

CREATE OR REPLACE VIEW active_stock_reservations AS
SELECT lot_id, location, sum(quantity) AS quantity
FROM stock_reservations
WHERE released_at IS NULL
GROUP BY lot_id, location;

CREATE TABLE IF NOT EXISTS sales_orders (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    buyer_id    BIGINT      NOT NULL REFERENCES counterparties(id),
    status      VARCHAR(30) NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'CONFIRMED', 'CANCELLED', 'SHIPPED')),
    created_by  BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    shipped_at  TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS sales_order_lines (
    order_id          BIGINT        NOT NULL REFERENCES sales_orders(id) ON DELETE CASCADE,
    item_id           BIGINT        NOT NULL REFERENCES catalog_items(id),
    quantity          NUMERIC(12,0) NOT NULL CHECK (quantity > 0),
    fixed_unit_price  NUMERIC(15, 3) CHECK (fixed_unit_price >= 0),
    PRIMARY KEY (order_id, item_id)
);

CREATE TABLE IF NOT EXISTS sales_prices (
    buyer_id    BIGINT REFERENCES counterparties(id),
    item_id     BIGINT         NOT NULL REFERENCES catalog_items(id),
    valid_from  DATE           NOT NULL,
    unit_price  NUMERIC(15, 3) NOT NULL CHECK (unit_price >= 0),
    UNIQUE NULLS NOT DISTINCT (buyer_id, item_id, valid_from)
);

ALTER TABLE stock_reservations ADD COLUMN IF NOT EXISTS sales_order_id BIGINT REFERENCES sales_orders(id);

CREATE UNIQUE INDEX IF NOT EXISTS stock_reservations_sale_lot_idx
    ON stock_reservations (sales_order_id, lot_id) WHERE sales_order_id IS NOT NULL;

ALTER TABLE stock_movements ADD COLUMN IF NOT EXISTS sales_order_id BIGINT REFERENCES sales_orders(id);

CREATE UNIQUE INDEX IF NOT EXISTS stock_movements_sale_lot_idx
    ON stock_movements (sales_order_id, lot_id) WHERE sales_order_id IS NOT NULL;

CREATE OR REPLACE VIEW sales_order_line_prices AS
SELECT l.order_id, l.item_id, l.quantity,
       CASE WHEN o.status = 'CREATED' THEN (
           SELECT p.unit_price FROM sales_prices p
           WHERE p.item_id = l.item_id AND (p.buyer_id = o.buyer_id OR p.buyer_id IS NULL)
             AND p.valid_from <= (o.created_at AT TIME ZONE 'Europe/Moscow')::date
           ORDER BY (p.buyer_id IS NOT NULL) DESC, p.valid_from DESC LIMIT 1
       ) ELSE l.fixed_unit_price END AS unit_price
FROM sales_order_lines l JOIN sales_orders o ON o.id = l.order_id;

CREATE TABLE IF NOT EXISTS roasting_tasks (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    green_lot_id       BIGINT        NOT NULL REFERENCES stock_lots(id),
    roast_degree_id    BIGINT        NOT NULL REFERENCES roast_degrees(id),
    loss_percent       NUMERIC(5, 3)  NOT NULL CHECK (loss_percent >= 0 AND loss_percent < 100),
    planned_green_kg   NUMERIC(15, 3) NOT NULL CHECK (planned_green_kg > 0),
    actual_green_kg    NUMERIC(15, 3) CHECK (actual_green_kg > 0),
    actual_roasted_kg  NUMERIC(15, 3) CHECK (actual_roasted_kg > 0),
    status             VARCHAR(30)   NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'COMPLETED')),
    output_lot_id      BIGINT        REFERENCES stock_lots(id),
    CHECK (actual_roasted_kg IS NULL OR (actual_green_kg IS NOT NULL AND actual_roasted_kg <= actual_green_kg))
);

CREATE TABLE IF NOT EXISTS packaging_tasks (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    finished_item_id   BIGINT        NOT NULL REFERENCES catalog_items(id),
    planned_packs      NUMERIC(12,0) NOT NULL CHECK (planned_packs > 0),
    actual_packs       NUMERIC(12,0) CHECK (actual_packs > 0),
    status             VARCHAR(30)   NOT NULL DEFAULT 'CREATED' CHECK (status IN ('CREATED', 'COMPLETED')),
    output_lot_id      BIGINT        REFERENCES stock_lots(id)
);

CREATE TABLE IF NOT EXISTS packaging_task_requirements (
    task_id        BIGINT         NOT NULL REFERENCES packaging_tasks(id) ON DELETE CASCADE,
    item_id        BIGINT         NOT NULL REFERENCES catalog_items(id),
    quantity       NUMERIC(15, 3)  NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (task_id, item_id)
);

ALTER TABLE stock_movements
    ADD COLUMN IF NOT EXISTS roasting_task_id BIGINT REFERENCES roasting_tasks(id),
    ADD COLUMN IF NOT EXISTS packaging_task_id BIGINT REFERENCES packaging_tasks(id);

-- Для существующих колонок проверка сохраняет типы представлений и права доступа.
DO '
DECLARE
    decimal_column record;
    constraint_name text;
BEGIN
    FOR decimal_column IN
        SELECT table_schema, table_name, column_name
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND numeric_scale = 6
          AND table_name IN (
              ''roast_degrees'', ''roasting_tasks'', ''packaging_specifications'',
              ''packaging_spec_materials'', ''packaging_task_requirements'',
              ''purchase_order_lines'', ''purchase_prices'', ''purchase_receipt_lines'',
              ''stock_movements'', ''stock_reservations'', ''sales_order_lines'', ''sales_prices''
          )
    LOOP
        constraint_name := decimal_column.column_name || ''_three_decimal_places_check'';
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint
            WHERE conrelid = format(''%I.%I'', decimal_column.table_schema, decimal_column.table_name)::regclass
              AND conname = constraint_name
        ) THEN
            EXECUTE format(
                ''ALTER TABLE %I.%I ADD CONSTRAINT %I CHECK (%I = trunc(%I, 3))'',
                decimal_column.table_schema, decimal_column.table_name, constraint_name,
                decimal_column.column_name, decimal_column.column_name
            );
        END IF;
    END LOOP;
END';
