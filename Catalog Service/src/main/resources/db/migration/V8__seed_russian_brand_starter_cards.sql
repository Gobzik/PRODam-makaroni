-- Стартовые карты: 5 брендов, которые user-service выдает при регистрации.
INSERT INTO cards (id, name, rarity, top_power, right_power, bottom_power, left_power,
                   artwork_url, element, version, created_at, updated_at)
VALUES
    ('gosuslugi',    'Госуслуги',   'COMMON', 2, 2, 2, 2, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('yandex',       'Яндекс',      'EPIC',   8, 8, 8, 8, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('2gis',         '2ГИС',        'EPIC',   3, 7, 4, 7, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('wildberries',  'Wildberries', 'EPIC',   3, 8, 8, 2, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('tbank',        'Т-Банк',      'EPIC',   9, 9, 2, 4, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

INSERT INTO card_versions (card_id, version, snapshot, created_at)
SELECT id,
       version,
       '{"id":"' || id || '","name":"' || name || '","version":' || version || '}',
       CURRENT_TIMESTAMP
FROM cards
WHERE id IN ('gosuslugi', 'yandex', '2gis', 'wildberries', 'tbank')
ON CONFLICT DO NOTHING;

