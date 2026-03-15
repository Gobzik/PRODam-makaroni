CREATE TABLE cards (
    id VARCHAR(64) PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(128) NOT NULL,
    description TEXT NOT NULL,
    rarity VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    top_power INT NOT NULL,
    right_power INT NOT NULL,
    bottom_power INT NOT NULL,
    left_power INT NOT NULL,
    mana_cost INT NOT NULL,
    artwork_url VARCHAR(512),
    synergy_tags TEXT NOT NULL,
    version BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE TABLE card_versions (
    id BIGSERIAL PRIMARY KEY,
    card_id VARCHAR(64) NOT NULL,
    version BIGINT NOT NULL,
    snapshot TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE balance_patches (
    id BIGSERIAL PRIMARY KEY,
    card_id VARCHAR(64) NOT NULL,
    author_id VARCHAR(64) NOT NULL,
    reason VARCHAR(256) NOT NULL,
    patch_payload TEXT NOT NULL,
    applied_version BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_cards_code ON cards(code);
CREATE INDEX idx_cards_rarity ON cards(rarity);
CREATE INDEX idx_cards_status ON cards(status);
CREATE INDEX idx_card_versions_card_id_version ON card_versions(card_id, version);
CREATE INDEX idx_balance_patches_card_id_created_at ON balance_patches(card_id, created_at DESC);

