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

CREATE TABLE IF NOT EXISTS player_season_stats (
    id                    VARCHAR(64)  NOT NULL PRIMARY KEY,
    season_id             VARCHAR(64)  NOT NULL REFERENCES season(id) ON DELETE CASCADE,
    user_id               VARCHAR(64)  NOT NULL,
    username              VARCHAR(128) NOT NULL,
    avatar_url            VARCHAR(512),
    season_rating         INT          NOT NULL DEFAULT 1000,
    season_wins           INT          NOT NULL DEFAULT 0,
    season_losses         INT          NOT NULL DEFAULT 0,
    season_matches_played INT          NOT NULL DEFAULT 0,
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    UNIQUE (season_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_pss_season_id ON player_season_stats (season_id);
CREATE INDEX IF NOT EXISTS idx_pss_season_rating_desc ON player_season_stats (season_id, season_rating DESC);

