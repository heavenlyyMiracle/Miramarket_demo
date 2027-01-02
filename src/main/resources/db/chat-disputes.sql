-- Hibernate creates the enum check on new tables but does not update an existing check.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = to_regclass('messages')
          AND conname = 'messages_type_check'
          AND pg_get_constraintdef(oid) NOT LIKE '%ORDER_AUTO_CONFIRMED%'
    ) THEN
        ALTER TABLE messages DROP CONSTRAINT messages_type_check,
            ADD CONSTRAINT messages_type_check CHECK (type IN (
                'TEXT', 'ORDER_CREATED', 'ORDER_COMPLETED', 'ORDER_CANCELED', 'ORDER_DELIVERED',
                'ORDER_DISPUTED', 'DISPUTE_RESOLVED', 'ADMIN_REPLY', 'ORDER_AUTO_CONFIRMED'
            ));
    END IF;
END
$$^^^
