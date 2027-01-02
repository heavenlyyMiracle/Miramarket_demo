-- Spring runs this before Hibernate. On a new database Hibernate creates orders.
DO $$
DECLARE
    orders_table regclass := to_regclass('orders');
BEGIN
    IF orders_table IS NULL THEN
        RETURN;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_attribute
        WHERE attrelid = orders_table AND attname = 'idempotency_key' AND attnotnull
    ) THEN
        ALTER TABLE orders ADD COLUMN IF NOT EXISTS idempotency_key uuid;
        UPDATE orders SET idempotency_key = gen_random_uuid() WHERE idempotency_key IS NULL;
        ALTER TABLE orders ALTER COLUMN idempotency_key SET NOT NULL;
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = orders_table AND conname = 'uk_order_buyer_idempotency'
    ) THEN
        ALTER TABLE orders ADD CONSTRAINT uk_order_buyer_idempotency
            UNIQUE (buyer_id, idempotency_key);
    END IF;
END
$$^^^
