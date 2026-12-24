ALTER TABLE idempotency_records
RENAME COLUMN user_sub TO user_sub_hash;

ALTER TABLE idempotency_records
RENAME COLUMN idempotency_key TO idempotency_key_hash;

ALTER TABLE idempotency_records
ALTER COLUMN user_sub_hash TYPE VARCHAR(64);

ALTER TABLE idempotency_records
ALTER COLUMN idempotency_key_hash TYPE VARCHAR(64);

ALTER TABLE idempotency_records
DROP CONSTRAINT idempotency_records_user_sub_check;

ALTER TABLE idempotency_records
DROP CONSTRAINT idempotency_records_idempotency_key_check;

ALTER TABLE idempotency_records
ADD CONSTRAINT idempotency_records_user_sub_hash_check
CHECK (user_sub_hash ~ '^[0-9a-f]{64}$');

ALTER TABLE idempotency_records
ADD CONSTRAINT idempotency_records_idempotency_key_hash_check
CHECK (idempotency_key_hash ~ '^[0-9a-f]{64}$');

ALTER TABLE idempotency_records
DROP CONSTRAINT idempotency_records_request_hash_check;

ALTER TABLE idempotency_records
ADD CONSTRAINT idempotency_records_request_hash_check
CHECK (request_hash ~ '^[0-9a-f]{64}$');