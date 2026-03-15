-- Safety migration for existing environments where V1 was applied before balance_patches was introduced.
CREATE TABLE IF NOT EXISTS balance_patches (
    id BIGSERIAL PRIMARY KEY,
    card_id VARCHAR(64) NOT NULL,
    author_id VARCHAR(64) NOT NULL,
    reason VARCHAR(256) NOT NULL,
    patch_payload TEXT NOT NULL,
    applied_version BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_balance_patches_card_id_created_at
    ON balance_patches(card_id, created_at DESC);

