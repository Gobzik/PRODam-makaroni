-- Ensure legacy phone column no longer blocks email-only registration.
-- Some environments may still keep NOT NULL on users.phone_e164.
DO $$
DECLARE
    users_table regclass := to_regclass('users');
BEGIN
    IF users_table IS NOT NULL AND EXISTS (
        SELECT 1
        FROM pg_attribute
        WHERE attrelid = users_table
          AND attname = 'phone_e164'
          AND attnotnull
    ) THEN
        ALTER TABLE users ALTER COLUMN phone_e164 DROP NOT NULL;
    END IF;
END $$;

