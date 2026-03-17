CREATE TABLE IF NOT EXISTS player_season_stats (
    id                    VARCHAR(64) NOT NULL PRIMARY KEY,
    season_id             VARCHAR(64) NOT NULL REFERENCES season(id) ON DELETE CASCADE,
    user_id               VARCHAR(64) NOT NULL,
    season_rating         INT         NOT NULL DEFAULT 1000,
    season_wins           INT         NOT NULL DEFAULT 0,
    season_losses         INT         NOT NULL DEFAULT 0,
    season_matches_played INT         NOT NULL DEFAULT 0,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (season_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_pss_season_id         ON player_season_stats (season_id);
CREATE INDEX IF NOT EXISTS idx_pss_user_id           ON player_season_stats (user_id);
CREATE INDEX IF NOT EXISTS idx_pss_season_rating_desc ON player_season_stats (season_id, season_rating DESC);

