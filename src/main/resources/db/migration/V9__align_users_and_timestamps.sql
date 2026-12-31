ALTER TABLE users
    ADD COLUMN IF NOT EXISTS full_name VARCHAR(100) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS password VARCHAR(255) NOT NULL DEFAULT '';

ALTER TABLE users
ALTER COLUMN email TYPE VARCHAR(120),
    ALTER COLUMN role TYPE VARCHAR(20);

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_schema = 'public' AND table_name = 'users' AND column_name = 'password_hash'
    ) THEN
ALTER TABLE users ALTER COLUMN password_hash DROP NOT NULL;
END IF;
END $$;