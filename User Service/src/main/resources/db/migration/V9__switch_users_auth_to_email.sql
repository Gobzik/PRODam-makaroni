-- Migrate users auth model from phone-based identity to email/password.

ALTER TABLE users ADD COLUMN IF NOT EXISTS email VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);

UPDATE users
SET email = lower('legacy_' || id || '@legacy.local')
WHERE email IS NULL;

UPDATE users
SET password_hash = 'LEGACY_PASSWORD_RESET_REQUIRED'
WHERE password_hash IS NULL;

ALTER TABLE users ALTER COLUMN email SET NOT NULL;
ALTER TABLE users ALTER COLUMN password_hash SET NOT NULL;

DO $$
BEGIN
	IF EXISTS (
		SELECT 1
		FROM information_schema.columns
		WHERE table_name = 'users' AND column_name = 'phone_e164'
	) THEN
		ALTER TABLE users ALTER COLUMN phone_e164 DROP NOT NULL;
	END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_ci ON users (LOWER(email));


