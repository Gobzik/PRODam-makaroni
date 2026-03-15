INSERT INTO cards (id, code, name, description, rarity, status, top_power, right_power, bottom_power, left_power, mana_cost, artwork_url, synergy_tags, version, created_at, updated_at)
VALUES
('CARD_001', 'CARD_001', 'City Sprinter', 'Fast unit with aggressive opening pressure.', 'COMMON', 'ACTIVE', 5, 6, 3, 4, 2, NULL, 'SPEED,CITY', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_002', 'CARD_002', 'Vault Keeper', 'Defensive card for long control games.', 'COMMON', 'ACTIVE', 4, 3, 6, 6, 2, NULL, 'DEFENSE,BANK', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_003', 'CARD_003', 'Bonus Hunter', 'Excels when chained with reward cards.', 'RARE', 'ACTIVE', 6, 7, 4, 5, 3, NULL, 'REWARD,CHAIN', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_004', 'CARD_004', 'Cashback Genie', 'Utility card with balanced sides.', 'RARE', 'ACTIVE', 5, 6, 6, 5, 3, NULL, 'CASHBACK,UTILITY', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_005', 'CARD_005', 'Credit Oracle', 'Predictive card with high top pressure.', 'EPIC', 'ACTIVE', 8, 6, 5, 7, 4, NULL, 'PREDICTION,CONTROL', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_006', 'CARD_006', 'Transfer Fox', 'Combo enabler for mobile actions.', 'COMMON', 'ACTIVE', 4, 7, 4, 5, 2, NULL, 'MOBILE,COMBO', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_007', 'CARD_007', 'Savings Titan', 'High-value stabilizer with late impact.', 'EPIC', 'ACTIVE', 7, 7, 8, 6, 4, NULL, 'SAVINGS,DEFENSE', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_008', 'CARD_008', 'SuperApp Hero', 'Meta defining card for ecosystem synergy.', 'LEGENDARY', 'ACTIVE', 9, 8, 8, 9, 5, NULL, 'ECOSYSTEM,SYNERGY', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_009', 'CARD_009', 'Daily Streak', 'Works best in retention-focused decks.', 'RARE', 'ACTIVE', 6, 5, 7, 5, 3, NULL, 'RETENTION,STREAK', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('CARD_010', 'CARD_010', 'Quest Pilot', 'Adaptive card for seasonal objectives.', 'RARE', 'ACTIVE', 7, 5, 6, 6, 3, NULL, 'SEASON,QUEST', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO card_versions (card_id, version, snapshot, created_at)
SELECT id,
       version,
       '{"id":"' || id || '","code":"' || code || '","version":' || version || '}',
       CURRENT_TIMESTAMP
FROM cards;

