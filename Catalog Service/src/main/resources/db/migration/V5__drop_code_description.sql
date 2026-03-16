-- V5: drop code and description columns (fields removed from card model)
ALTER TABLE cards DROP COLUMN IF EXISTS code;
ALTER TABLE cards DROP COLUMN IF EXISTS description;

