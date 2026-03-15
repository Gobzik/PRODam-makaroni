CREATE TABLE users (
    id VARCHAR(64) PRIMARY KEY,
    phone_e164 VARCHAR(20) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL,
    display_name VARCHAR(64) NOT NULL,
    avatar_url VARCHAR(512),
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    last_login_at TIMESTAMP NULL
);

CREATE TABLE decks (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    name VARCHAR(64) NOT NULL,
    card_ids TEXT NOT NULL,
    is_active BOOLEAN NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE card_ownership (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    card_id VARCHAR(64) NOT NULL,
    quantity INT NOT NULL,
    CONSTRAINT uq_card_owner UNIQUE(user_id, card_id)
);

CREATE TABLE player_progress (
    user_id VARCHAR(64) PRIMARY KEY,
    rating INT NOT NULL,
    level INT NOT NULL,
    experience INT NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE refresh_tokens (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE audit_events (
    id VARCHAR(64) PRIMARY KEY,
    actor_id VARCHAR(64),
    request_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_decks_user_id ON decks(user_id);
CREATE INDEX idx_cards_user_id ON card_ownership(user_id);
CREATE INDEX idx_audit_created_at ON audit_events(created_at DESC);

