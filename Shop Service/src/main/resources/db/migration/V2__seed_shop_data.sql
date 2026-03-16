INSERT INTO booster_products (id, name, description, price_coins, cards_per_pack, guaranteed_cards, enabled, display_order)
VALUES
    ('BOOSTER_STARTER', 'Starter Booster', 'Базовый бустер с гарантированной редкой картой.', 120, 4, 1, TRUE, 1),
    ('BOOSTER_PREMIUM', 'Premium Booster', 'Премиальный бустер с повышенным шансом редких карт.', 240, 5, 2, TRUE, 2)
ON CONFLICT (id) DO NOTHING;

INSERT INTO booster_drop_entries (id, booster_id, card_id, pool_type, weight, enabled)
VALUES
    ('drop-1', 'BOOSTER_STARTER', 'CARD_001', 'STANDARD', 35, TRUE),
    ('drop-2', 'BOOSTER_STARTER', 'CARD_002', 'STANDARD', 35, TRUE),
    ('drop-3', 'BOOSTER_STARTER', 'CARD_006', 'STANDARD', 20, TRUE),
    ('drop-4', 'BOOSTER_STARTER', 'CARD_003', 'STANDARD', 10, TRUE),
    ('drop-5', 'BOOSTER_STARTER', 'CARD_003', 'GUARANTEED', 60, TRUE),
    ('drop-6', 'BOOSTER_STARTER', 'CARD_004', 'GUARANTEED', 30, TRUE),
    ('drop-7', 'BOOSTER_STARTER', 'CARD_009', 'GUARANTEED', 10, TRUE),

    ('drop-8', 'BOOSTER_PREMIUM', 'CARD_001', 'STANDARD', 10, TRUE),
    ('drop-9', 'BOOSTER_PREMIUM', 'CARD_002', 'STANDARD', 10, TRUE),
    ('drop-10', 'BOOSTER_PREMIUM', 'CARD_003', 'STANDARD', 20, TRUE),
    ('drop-11', 'BOOSTER_PREMIUM', 'CARD_004', 'STANDARD', 20, TRUE),
    ('drop-12', 'BOOSTER_PREMIUM', 'CARD_005', 'STANDARD', 15, TRUE),
    ('drop-13', 'BOOSTER_PREMIUM', 'CARD_007', 'STANDARD', 15, TRUE),
    ('drop-14', 'BOOSTER_PREMIUM', 'CARD_010', 'STANDARD', 10, TRUE),

    ('drop-15', 'BOOSTER_PREMIUM', 'CARD_005', 'GUARANTEED', 40, TRUE),
    ('drop-16', 'BOOSTER_PREMIUM', 'CARD_007', 'GUARANTEED', 35, TRUE),
    ('drop-17', 'BOOSTER_PREMIUM', 'CARD_008', 'GUARANTEED', 25, TRUE)
ON CONFLICT (id) DO NOTHING;

INSERT INTO ecosystem_tasks (id, title, description, action_label, reward_coins, target_progress, simulation_progress_step, enabled, display_order)
VALUES
    ('TASK_LOGIN_WEEK', 'Открывай приложение 7 дней', 'Заходите в приложение ежедневно, чтобы прокачивать экосистемный прогресс.', 'Открыть приложение', 90, 7, 1, TRUE, 1),
    ('TASK_MATCHES_5', 'Сыграй 5 матчей', 'Проводите матчи в Triple Triad и получайте монеты за активность.', 'Сыграть матч', 130, 5, 1, TRUE, 2),
    ('TASK_SHARE_PROFILE', 'Поделись профилем 3 раза', 'Симуляция активности в экосистеме: публикация профиля в партнерских каналах.', 'Поделиться профилем', 70, 3, 1, TRUE, 3)
ON CONFLICT (id) DO NOTHING;

