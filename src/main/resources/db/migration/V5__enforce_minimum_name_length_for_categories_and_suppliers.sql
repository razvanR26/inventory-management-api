ALTER TABLE inventory.categories
DROP CONSTRAINT categories_name_check;

ALTER TABLE inventory.categories
    ADD CONSTRAINT categories_name_check
    CHECK (CHAR_LENGTH(TRIM(name)) >= 3);

ALTER TABLE inventory.suppliers
DROP CONSTRAINT suppliers_name_check;

ALTER TABLE inventory.suppliers
    ADD CONSTRAINT suppliers_name_check
    CHECK (CHAR_LENGTH(TRIM(name)) >= 3);