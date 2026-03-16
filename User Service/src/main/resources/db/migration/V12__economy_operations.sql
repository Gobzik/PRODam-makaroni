CREATE TABLE IF NOT EXISTS economy_operations (
    operation_id VARCHAR(128) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    request_fingerprint VARCHAR(512) NOT NULL,
    coins_delta INT NOT NULL,
    granted_cards_json TEXT NOT NULL,
    resulting_coins INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_economy_operations_user_id ON economy_operations (user_id);

