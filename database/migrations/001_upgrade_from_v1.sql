-- ONLY for a database created by the first version of this project. A new database does not need it.
-- Back up first:   pg_dump "<connection string>" -Fc -f before-upgrade.dump
-- Run once:        psql "<connection string>" -v ON_ERROR_STOP=1 -f database/migrations/001_upgrade_from_v1.sql
-- Nothing is deleted. The old prediction columns are kept, but are no longer required.
BEGIN;

ALTER TABLE users DROP CONSTRAINT IF EXISTS users_username_key;
ALTER TABLE users ALTER COLUMN username TYPE VARCHAR(60);
ALTER TABLE chat_messages ALTER COLUMN username TYPE VARCHAR(60);
ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS hidden BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE predictions ADD COLUMN IF NOT EXISTS round_seq BIGINT NOT NULL DEFAULT 0;
ALTER TABLE predictions ADD COLUMN IF NOT EXISTS bucket VARCHAR(5);
UPDATE predictions SET bucket = CASE WHEN predicted_runs <= 5 THEN '0-5'
                                     WHEN predicted_runs <= 10 THEN '6-10' ELSE '11+' END
 WHERE bucket IS NULL;
ALTER TABLE predictions ALTER COLUMN bucket SET NOT NULL;
ALTER TABLE predictions ADD CONSTRAINT predictions_bucket_check CHECK (bucket IN ('0-5', '6-10', '11+'));
ALTER TABLE predictions ALTER COLUMN predicted_runs DROP NOT NULL;
ALTER TABLE predictions ALTER COLUMN predicted_wicket DROP NOT NULL;
ALTER TABLE predictions DROP CONSTRAINT IF EXISTS predictions_user_id_match_id_innings_over_no_key;
ALTER TABLE predictions ADD CONSTRAINT predictions_one_per_over UNIQUE (user_id, match_id, round_seq, innings, over_no);

COMMIT;
