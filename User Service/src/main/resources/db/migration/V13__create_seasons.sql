CREATE TABLE IF NOT EXISTS season (
    id         VARCHAR(64)  NOT NULL PRIMARY KEY,
    name       VARCHAR(128) NOT NULL,
    starts_at  TIMESTAMPTZ  NOT NULL,
    ends_at    TIMESTAMPTZ  NOT NULL,
    is_active  BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_season_ends_after_starts CHECK (ends_at > starts_at)
);

CREATE UNIQUE INDEX IF NOT EXISTS uidx_season_one_active
    ON season (is_active)
    WHERE is_active = TRUE;

