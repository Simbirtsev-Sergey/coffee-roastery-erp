CREATE TABLE IF NOT EXISTS users (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    login                VARCHAR(50)  NOT NULL UNIQUE,
    full_name            VARCHAR(150) NOT NULL,
    email                VARCHAR(150) NOT NULL UNIQUE,
    password_hash        VARCHAR(100) NOT NULL,
    must_change_password BOOLEAN      NOT NULL DEFAULT TRUE,
    role                 VARCHAR(30)  NOT NULL,
    enabled              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT users_role_check CHECK (role IN (
        'ADMIN', 'MANAGER', 'PROCUREMENT_MANAGER', 'SALES_MANAGER',
        'STOREKEEPER', 'TECHNOLOGIST', 'ACCOUNTANT'
    ))
);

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
    category  VARCHAR(30)  NOT NULL CHECK (category IN (
        'GREEN_COFFEE', 'ROASTED_COFFEE', 'PACKAGING', 'FINISHED_GOODS'
    )),
    unit      VARCHAR(30)  NOT NULL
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
    quantity  NUMERIC(18, 6) NOT NULL CHECK (quantity > 0),
    PRIMARY KEY (order_id, item_id)
);

ALTER TABLE purchase_order_lines
    ADD COLUMN IF NOT EXISTS fixed_unit_price NUMERIC(18, 6) CHECK (fixed_unit_price >= 0);

CREATE TABLE IF NOT EXISTS purchase_prices (
    supplier_id  BIGINT         NOT NULL REFERENCES counterparties(id),
    item_id      BIGINT         NOT NULL REFERENCES catalog_items(id),
    valid_from   DATE           NOT NULL,
    unit_price   NUMERIC(18, 6) NOT NULL CHECK (unit_price >= 0),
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
    quantity    NUMERIC(18, 6) NOT NULL CHECK (quantity > 0),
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
