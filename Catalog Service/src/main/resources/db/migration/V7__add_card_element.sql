-- Добавляем поле element (стихия) к карте. NULL = нет стихии.
ALTER TABLE cards ADD COLUMN IF NOT EXISTS element VARCHAR(32) NULL;

