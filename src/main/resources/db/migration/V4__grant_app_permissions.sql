GRANT SELECT, INSERT, UPDATE
    ON inventory.categories
    TO inventory_app;

GRANT SELECT, INSERT, UPDATE
    ON inventory.suppliers
    TO inventory_app;

GRANT SELECT, INSERT, UPDATE
    ON inventory.products
    TO inventory_app;

GRANT SELECT, INSERT, UPDATE
    ON inventory.product_supplier
    TO inventory_app;

GRANT SELECT, INSERT, UPDATE
    ON inventory.inventory
    TO inventory_app;

GRANT SELECT, INSERT
    ON inventory.stock_movements
    TO inventory_app;

GRANT SELECT, INSERT, UPDATE, DELETE
    ON inventory.idempotency_records
    TO inventory_app;