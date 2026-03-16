-- Legacy safety migration:
-- old environments may still have cards.code NOT NULL from early schema.
-- New service model no longer writes this column, so keep it nullable when column exists.
DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = 'public'
          AND table_name = 'cards'
          AND column_name = 'code'
    ) THEN
        EXECUTE 'ALTER TABLE cards ALTER COLUMN code DROP NOT NULL';
    END IF;
END $$;

