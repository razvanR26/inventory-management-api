CREATE UNIQUE INDEX idx_unique_categories_name
    ON categories (LOWER(name));

CREATE INDEX idx_categories_partial_name_search
    ON categories USING GIN (LOWER(name) gin_trgm_ops);

CREATE UNIQUE INDEX idx_unique_suppliers_name
    ON suppliers (LOWER(name));

CREATE INDEX idx_suppliers_partial_name_search
    ON suppliers USING GIN (LOWER(name) gin_trgm_ops);

CREATE UNIQUE INDEX idx_unique_suppliers_email
    ON suppliers (LOWER(email))
    WHERE email IS NOT NULL;

CREATE INDEX idx_products_partial_name_search
    ON products USING GIN (LOWER(name) gin_trgm_ops);

CREATE INDEX idx_category_id_filter
    ON products (category_id);

CREATE INDEX idx_product_id
    ON product_supplier (product_id);

CREATE INDEX idx_supplier_id
    ON product_supplier (supplier_id);

CREATE UNIQUE INDEX idx_unique_product_supplier_association
    ON product_supplier (product_id, supplier_id)
    WHERE active = TRUE;

CREATE INDEX idx_stock_movements_inventory_created_at
    ON stock_movements (inventory_id, created_at);

CREATE INDEX idx_idempotency_expires_at
    ON idempotency_records (expires_at);