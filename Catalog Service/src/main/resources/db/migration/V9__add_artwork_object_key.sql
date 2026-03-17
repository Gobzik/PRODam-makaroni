-- Храним ключ объекта в S3 отдельно от публичного URL,
-- чтобы можно было менять CDN/base URL без массовой миграции данных.
ALTER TABLE cards
    ADD COLUMN IF NOT EXISTS artwork_object_key VARCHAR(512);

