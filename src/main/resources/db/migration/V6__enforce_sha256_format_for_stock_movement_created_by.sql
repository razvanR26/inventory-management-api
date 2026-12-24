ALTER TABLE stock_movements
DROP CONSTRAINT stock_movements_created_by_check;

ALTER TABLE stock_movements
ALTER COLUMN created_by TYPE VARCHAR(64);

ALTER TABLE stock_movements
ADD CONSTRAINT stock_movements_created_by_sha256_check
CHECK (created_by ~ '^[0-9a-f]{64}$');