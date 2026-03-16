-- Flyway hardening for legacy volumes where player_friends might be missing.
-- Idempotent by design: safe to run on already aligned schema.

CREATE TABLE IF NOT EXISTS player_friends (
    player_id VARCHAR(64) NOT NULL,
    friend_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    PRIMARY KEY (player_id, friend_id)
);

CREATE INDEX IF NOT EXISTS idx_player_friends_player_id ON player_friends(player_id);
CREATE INDEX IF NOT EXISTS idx_player_friends_friend_id ON player_friends(friend_id);

CREATE TABLE IF NOT EXISTS player_progress (
    user_id VARCHAR(64) PRIMARY KEY,
    rating INT NOT NULL DEFAULT 1000,
    level INT NOT NULL DEFAULT 1,
    experience INT NOT NULL DEFAULT 0,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS wins INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS losses INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS matches_played INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS current_streak INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS coins INT;

UPDATE player_progress SET wins = COALESCE(wins, 0) WHERE wins IS NULL;
UPDATE player_progress SET losses = COALESCE(losses, 0) WHERE losses IS NULL;
UPDATE player_progress SET matches_played = COALESCE(matches_played, 0) WHERE matches_played IS NULL;
UPDATE player_progress SET current_streak = COALESCE(current_streak, 0) WHERE current_streak IS NULL;
UPDATE player_progress SET coins = COALESCE(coins, 0) WHERE coins IS NULL;

ALTER TABLE player_progress ALTER COLUMN wins SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN losses SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN matches_played SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN current_streak SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN coins SET NOT NULL;

