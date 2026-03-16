-- Drop removed columns: status, mana_cost, synergy_tags from cards table.
ALTER TABLE cards DROP COLUMN IF EXISTS status;
ALTER TABLE cards DROP COLUMN IF EXISTS mana_cost;
ALTER TABLE cards DROP COLUMN IF EXISTS synergy_tags;

