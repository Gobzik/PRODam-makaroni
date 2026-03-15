-- Hardening migration for environments with persistent volumes where tables exist
-- but required columns are missing or nullable.

CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(64) PRIMARY KEY,
    phone_e164 VARCHAR(20) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL,
    display_name VARCHAR(64) NOT NULL,
    avatar_url VARCHAR(512),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    last_login_at TIMESTAMP NULL
);

ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_e164 VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS status VARCHAR(32);
ALTER TABLE users ADD COLUMN IF NOT EXISTS display_name VARCHAR(64);
ALTER TABLE users ADD COLUMN IF NOT EXISTS avatar_url VARCHAR(512);
ALTER TABLE users ADD COLUMN IF NOT EXISTS created_at TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP;
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_login_at TIMESTAMP;

UPDATE users
SET phone_e164 = '+000' || substr(md5(id), 1, 10)
WHERE phone_e164 IS NULL;
UPDATE users SET status = 'PENDING_VERIFICATION' WHERE status IS NULL;
UPDATE users
SET display_name = COALESCE(NULLIF(phone_e164, ''), 'unknown-user')
WHERE display_name IS NULL;
UPDATE users SET created_at = NOW() WHERE created_at IS NULL;
UPDATE users SET updated_at = NOW() WHERE updated_at IS NULL;

ALTER TABLE users ALTER COLUMN phone_e164 SET NOT NULL;
ALTER TABLE users ALTER COLUMN status SET NOT NULL;
ALTER TABLE users ALTER COLUMN display_name SET NOT NULL;
ALTER TABLE users ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE users ALTER COLUMN updated_at SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uq_users_phone_e164'
    ) THEN
        IF NOT EXISTS (
            SELECT phone_e164
            FROM users
            GROUP BY phone_e164
            HAVING COUNT(*) > 1
        ) THEN
            ALTER TABLE users
                ADD CONSTRAINT uq_users_phone_e164 UNIQUE(phone_e164);
        ELSE
            RAISE NOTICE 'Skip uq_users_phone_e164: duplicate phone_e164 values found';
        END IF;
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS decks (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    card_ids TEXT NOT NULL,
    is_active BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

ALTER TABLE decks ADD COLUMN IF NOT EXISTS user_id VARCHAR(64);
ALTER TABLE decks ADD COLUMN IF NOT EXISTS name VARCHAR(64);
ALTER TABLE decks ADD COLUMN IF NOT EXISTS card_ids TEXT;
ALTER TABLE decks ADD COLUMN IF NOT EXISTS is_active BOOLEAN;
ALTER TABLE decks ADD COLUMN IF NOT EXISTS created_at TIMESTAMP;
ALTER TABLE decks ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP;

UPDATE decks SET user_id = COALESCE(user_id, 'unknown-user') WHERE user_id IS NULL;
UPDATE decks SET name = COALESCE(name, 'default') WHERE name IS NULL;
UPDATE decks SET card_ids = COALESCE(card_ids, '[]') WHERE card_ids IS NULL;
UPDATE decks SET is_active = COALESCE(is_active, FALSE) WHERE is_active IS NULL;
UPDATE decks SET created_at = NOW() WHERE created_at IS NULL;
UPDATE decks SET updated_at = NOW() WHERE updated_at IS NULL;

ALTER TABLE decks ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE decks ALTER COLUMN name SET NOT NULL;
ALTER TABLE decks ALTER COLUMN card_ids SET NOT NULL;
ALTER TABLE decks ALTER COLUMN is_active SET NOT NULL;
ALTER TABLE decks ALTER COLUMN created_at SET NOT NULL;
ALTER TABLE decks ALTER COLUMN updated_at SET NOT NULL;

CREATE TABLE IF NOT EXISTS card_ownership (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    card_id VARCHAR(64) NOT NULL,
    quantity INT NOT NULL
);

ALTER TABLE card_ownership ADD COLUMN IF NOT EXISTS user_id VARCHAR(64);
ALTER TABLE card_ownership ADD COLUMN IF NOT EXISTS card_id VARCHAR(64);
ALTER TABLE card_ownership ADD COLUMN IF NOT EXISTS quantity INT;

UPDATE card_ownership SET user_id = COALESCE(user_id, 'unknown-user') WHERE user_id IS NULL;
UPDATE card_ownership SET card_id = COALESCE(card_id, 'unknown-card') WHERE card_id IS NULL;
UPDATE card_ownership SET quantity = COALESCE(quantity, 1) WHERE quantity IS NULL;

ALTER TABLE card_ownership ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE card_ownership ALTER COLUMN card_id SET NOT NULL;
ALTER TABLE card_ownership ALTER COLUMN quantity SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'uq_card_owner'
    ) THEN
        IF NOT EXISTS (
            SELECT user_id, card_id
            FROM card_ownership
            GROUP BY user_id, card_id
            HAVING COUNT(*) > 1
        ) THEN
            ALTER TABLE card_ownership
                ADD CONSTRAINT uq_card_owner UNIQUE(user_id, card_id);
        ELSE
            RAISE NOTICE 'Skip uq_card_owner: duplicate pairs found';
        END IF;
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS player_progress (
    user_id VARCHAR(64) PRIMARY KEY,
    rating INT NOT NULL,
    level INT NOT NULL,
    experience INT NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS rating INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS level INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS experience INT;
ALTER TABLE player_progress ADD COLUMN IF NOT EXISTS updated_at TIMESTAMP;

UPDATE player_progress SET rating = COALESCE(rating, 1000) WHERE rating IS NULL;
UPDATE player_progress SET level = COALESCE(level, 1) WHERE level IS NULL;
UPDATE player_progress SET experience = COALESCE(experience, 0) WHERE experience IS NULL;
UPDATE player_progress SET updated_at = NOW() WHERE updated_at IS NULL;

ALTER TABLE player_progress ALTER COLUMN rating SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN level SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN experience SET NOT NULL;
ALTER TABLE player_progress ALTER COLUMN updated_at SET NOT NULL;

CREATE TABLE IF NOT EXISTS refresh_tokens (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL
);

ALTER TABLE refresh_tokens ADD COLUMN IF NOT EXISTS user_id VARCHAR(64);
ALTER TABLE refresh_tokens ADD COLUMN IF NOT EXISTS token_hash VARCHAR(128);
ALTER TABLE refresh_tokens ADD COLUMN IF NOT EXISTS expires_at TIMESTAMP;
ALTER TABLE refresh_tokens ADD COLUMN IF NOT EXISTS revoked_at TIMESTAMP;
ALTER TABLE refresh_tokens ADD COLUMN IF NOT EXISTS created_at TIMESTAMP;

UPDATE refresh_tokens SET user_id = COALESCE(user_id, 'unknown-user') WHERE user_id IS NULL;
UPDATE refresh_tokens SET token_hash = COALESCE(token_hash, md5(id || NOW()::text)) WHERE token_hash IS NULL;
UPDATE refresh_tokens SET expires_at = NOW() WHERE expires_at IS NULL;
UPDATE refresh_tokens SET created_at = NOW() WHERE created_at IS NULL;

ALTER TABLE refresh_tokens ALTER COLUMN user_id SET NOT NULL;
ALTER TABLE refresh_tokens ALTER COLUMN token_hash SET NOT NULL;
ALTER TABLE refresh_tokens ALTER COLUMN expires_at SET NOT NULL;
ALTER TABLE refresh_tokens ALTER COLUMN created_at SET NOT NULL;

CREATE TABLE IF NOT EXISTS audit_events (
    id VARCHAR(64) PRIMARY KEY,
    actor_id VARCHAR(64),
    request_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

ALTER TABLE audit_events ADD COLUMN IF NOT EXISTS actor_id VARCHAR(64);
ALTER TABLE audit_events ADD COLUMN IF NOT EXISTS request_id VARCHAR(64);
ALTER TABLE audit_events ADD COLUMN IF NOT EXISTS event_type VARCHAR(64);
ALTER TABLE audit_events ADD COLUMN IF NOT EXISTS payload_json TEXT;
ALTER TABLE audit_events ADD COLUMN IF NOT EXISTS created_at TIMESTAMP;

UPDATE audit_events SET request_id = COALESCE(request_id, id) WHERE request_id IS NULL;
UPDATE audit_events SET event_type = COALESCE(event_type, 'UNKNOWN') WHERE event_type IS NULL;
UPDATE audit_events SET payload_json = COALESCE(payload_json, '{}') WHERE payload_json IS NULL;
UPDATE audit_events SET created_at = NOW() WHERE created_at IS NULL;

ALTER TABLE audit_events ALTER COLUMN request_id SET NOT NULL;
ALTER TABLE audit_events ALTER COLUMN event_type SET NOT NULL;
ALTER TABLE audit_events ALTER COLUMN payload_json SET NOT NULL;
ALTER TABLE audit_events ALTER COLUMN created_at SET NOT NULL;

CREATE INDEX IF NOT EXISTS idx_decks_user_id ON decks(user_id);
CREATE INDEX IF NOT EXISTS idx_cards_user_id ON card_ownership(user_id);
CREATE INDEX IF NOT EXISTS idx_audit_created_at ON audit_events(created_at DESC);


