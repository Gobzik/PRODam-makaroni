CREATE TABLE IF NOT EXISTS booster_products (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    description VARCHAR(512),
    price_coins INT NOT NULL,
    cards_per_pack INT NOT NULL,
    guaranteed_cards INT NOT NULL DEFAULT 0,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS booster_drop_entries (
    id VARCHAR(64) PRIMARY KEY,
    booster_id VARCHAR(64) NOT NULL,
    card_id VARCHAR(64) NOT NULL,
    pool_type VARCHAR(32) NOT NULL,
    weight INT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booster_drop_entries_booster FOREIGN KEY (booster_id) REFERENCES booster_products (id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_booster_drop_entries_booster ON booster_drop_entries (booster_id);

CREATE TABLE IF NOT EXISTS ecosystem_tasks (
    id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(128) NOT NULL,
    description VARCHAR(512) NOT NULL,
    action_label VARCHAR(128) NOT NULL,
    reward_coins INT NOT NULL,
    target_progress INT NOT NULL,
    simulation_progress_step INT NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS ecosystem_task_progress (
    id VARCHAR(128) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    task_id VARCHAR(64) NOT NULL,
    current_progress INT NOT NULL DEFAULT 0,
    completed_at TIMESTAMP NULL,
    claimed_at TIMESTAMP NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_task_progress_task FOREIGN KEY (task_id) REFERENCES ecosystem_tasks (id) ON DELETE CASCADE,
    CONSTRAINT uq_task_progress_user_task UNIQUE (user_id, task_id)
);
CREATE INDEX IF NOT EXISTS idx_task_progress_user ON ecosystem_task_progress (user_id);

CREATE TABLE IF NOT EXISTS booster_purchases (
    id VARCHAR(64) PRIMARY KEY,
    request_id VARCHAR(128) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    booster_id VARCHAR(64) NOT NULL,
    price_coins INT NOT NULL,
    granted_cards_json TEXT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booster_purchases_booster FOREIGN KEY (booster_id) REFERENCES booster_products (id),
    CONSTRAINT uq_booster_purchases_request UNIQUE (request_id)
);
CREATE INDEX IF NOT EXISTS idx_booster_purchases_user ON booster_purchases (user_id);

CREATE TABLE IF NOT EXISTS ecosystem_task_claims (
    id VARCHAR(128) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    task_id VARCHAR(64) NOT NULL,
    reward_coins INT NOT NULL,
    request_id VARCHAR(128),
    claimed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_task_claim_task FOREIGN KEY (task_id) REFERENCES ecosystem_tasks (id) ON DELETE CASCADE,
    CONSTRAINT uq_task_claim_user_task UNIQUE (user_id, task_id)
);

