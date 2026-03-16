-- Стартовые карты: 5 российских брендов. Выдаются каждому новому пользователю.
INSERT INTO cards (id, name, rarity, top_power, right_power, bottom_power, left_power,
                   artwork_url, element, version, created_at, updated_at)
VALUES
    ('CARD_GOSUSLUGI',    'Госуслуги',   'COMMON', 4, 4, 4, 4, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('CARD_YANDEX',       'Яндекс',      'COMMON', 5, 6, 4, 5, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('CARD_2GIS',         '2ГИС',        'COMMON', 6, 4, 5, 4, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('CARD_WILDBERRIES',  'Wildberries', 'COMMON', 5, 5, 5, 5, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('CARD_TINKOFF',      'Тинькофф',   'COMMON', 4, 5, 6, 5, NULL, NULL, 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
ON CONFLICT (id) DO NOTHING;

INSERT INTO card_versions (card_id, version, snapshot, created_at)
SELECT id,
       version,
       '{"id":"' || id || '","name":"' || name || '","version":' || version || '}',
       CURRENT_TIMESTAMP
FROM cards
WHERE id IN ('CARD_GOSUSLUGI', 'CARD_YANDEX', 'CARD_2GIS', 'CARD_WILDBERRIES', 'CARD_TINKOFF')
ON CONFLICT DO NOTHING;

