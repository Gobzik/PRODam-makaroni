-- Add friend requests storage and enforce case-insensitive unique display names.

CREATE TABLE IF NOT EXISTS friend_requests (
    requester_id VARCHAR(64) NOT NULL,
    recipient_id VARCHAR(64) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    PRIMARY KEY (requester_id, recipient_id)
);

CREATE INDEX IF NOT EXISTS idx_friend_requests_recipient_id ON friend_requests(recipient_id);
CREATE INDEX IF NOT EXISTS idx_friend_requests_requester_id ON friend_requests(requester_id);

-- Ensure no self-requests remain before adding checks.
DELETE FROM friend_requests WHERE requester_id = recipient_id;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'chk_friend_requests_not_self'
    ) THEN
        ALTER TABLE friend_requests
            ADD CONSTRAINT chk_friend_requests_not_self CHECK (requester_id <> recipient_id);
    END IF;
END $$;

-- Normalize duplicate nicknames before creating unique index.
WITH duplicates AS (
    SELECT id,
           display_name,
           row_number() OVER (PARTITION BY lower(display_name) ORDER BY created_at, id) AS rn
    FROM users
)
UPDATE users u
SET display_name = substring(d.display_name from 1 for 52) || '_' || substring(u.id from 1 for 11)
FROM duplicates d
WHERE u.id = d.id
  AND d.rn > 1;

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_display_name_ci ON users (LOWER(display_name));

