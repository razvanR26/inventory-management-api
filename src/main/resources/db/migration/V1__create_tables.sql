CREATE TABLE categories
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name        VARCHAR(60) NOT NULL CHECK (LENGTH(TRIM(name)) > 0),
    description VARCHAR(250),
    active      BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE suppliers
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL CHECK (LENGTH(TRIM(name)) > 0),
    email      VARCHAR(254),
    address    VARCHAR(250),
    telephone  VARCHAR(30),
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE products
(
    id  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku VARCHAR(30) UNIQUE NOT NULL CHECK (LENGTH(sku) >= 3 AND sku ~ '^[A-Z0-9-]+$'),
    name VARCHAR(100) NOT NULL CHECK (LENGTH(TRIM(name)) >= 3),
    description VARCHAR(500),
    price NUMERIC(12, 2) NOT NULL CHECK (price > 0),
    category_id BIGINT NOT NULL REFERENCES categories(id),
    min_stock BIGINT NOT NULL DEFAULT 0 CHECK (min_stock >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product_supplier
(
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id     BIGINT         NOT NULL REFERENCES products (id),
    supplier_id    BIGINT         NOT NULL REFERENCES suppliers (id),
    purchase_price NUMERIC(12, 2) NOT NULL CHECK (purchase_price > 0),
    active         BOOLEAN        NOT NULL DEFAULT TRUE,
    valid_from     TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    valid_until    TIMESTAMPTZ CHECK (valid_until >= valid_from),
    CHECK ((active = TRUE AND valid_until IS NULL) OR (active = FALSE AND valid_until IS NOT NULL))
);

CREATE TABLE inventory
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id BIGINT UNIQUE NOT NULL REFERENCES products (id),
    quantity   BIGINT        NOT NULL DEFAULT 0 CHECK (quantity >= 0 AND quantity <= 1000000),
    version    BIGINT        NOT NULL DEFAULT 0 CHECK (version >= 0),
    updated_at TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE stock_movements
(
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    inventory_id      BIGINT       NOT NULL REFERENCES inventory (id),
    inventory_version BIGINT       NOT NULL CHECK (inventory_version > 0),
    type              VARCHAR(20)  NOT NULL CHECK (type IN ('STOCK_IN', 'STOCK_OUT', 'ADJUSTMENT')),
    quantity_before   BIGINT       NOT NULL CHECK (quantity_before >= 0 AND quantity_before <= 1000000),
    quantity_after    BIGINT       NOT NULL CHECK (quantity_after >= 0 AND quantity_after <= 1000000),
    quantity_changed  BIGINT       NOT NULL CHECK (quantity_changed = quantity_after - quantity_before),
    reason            VARCHAR(500) NOT NULL CHECK (LENGTH(TRIM(reason)) > 0),
    created_by        VARCHAR(255) NOT NULL CHECK (LENGTH(TRIM(created_by)) > 0),
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    correction_of_id  BIGINT UNIQUE,
    CHECK (
        (type = 'STOCK_IN' AND quantity_changed > 0) OR (type = 'STOCK_OUT' AND quantity_changed < 0) OR (type = 'ADJUSTMENT' AND quantity_changed <> 0)),
    UNIQUE (inventory_id, inventory_version),
    UNIQUE (id, inventory_id),
    FOREIGN KEY (correction_of_id, inventory_id)
        REFERENCES stock_movements (id, inventory_id)
);

CREATE TABLE idempotency_records
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_sub        VARCHAR(255) NOT NULL CHECK (LENGTH(TRIM(user_sub)) > 0),
    idempotency_key VARCHAR(255) NOT NULL CHECK (LENGTH(TRIM(idempotency_key)) > 0),
    request_hash    VARCHAR(64)  NOT NULL,
    status          VARCHAR(20)  NOT NULL CHECK (status IN ('IN_PROGRESS', 'COMPLETED')),
    response_status INTEGER,
    response_body   JSONB,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at      TIMESTAMPTZ  NOT NULL,
    completed_at    TIMESTAMPTZ,
    UNIQUE (user_sub, idempotency_key),
    CHECK (LENGTH(request_hash) = 64 AND request_hash ~ '^[A-Fa-f0-9]+$'),
    CHECK (expires_at > created_at),
    CHECK ((status = 'IN_PROGRESS' AND response_status IS NULL) OR (status = 'COMPLETED' AND response_status IS NOT NULL)),
    CHECK ((status = 'IN_PROGRESS' AND response_body IS NULL) OR (status = 'COMPLETED' AND response_body IS NOT NULL)),
    CHECK ((status = 'IN_PROGRESS' AND completed_at IS NULL) OR (status = 'COMPLETED' AND completed_at IS NOT NULL)),
    CHECK (response_status IS NULL OR response_status BETWEEN 100 AND 599)
);
