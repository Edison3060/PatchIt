ALTER TABLE resolve.principals
    ALTER COLUMN login_name TYPE varchar(254),
    ADD COLUMN IF NOT EXISTS display_name varchar(120);

ALTER TABLE resolve.principals
    DROP CONSTRAINT IF EXISTS principal_login_valid;

ALTER TABLE resolve.principals
    ADD CONSTRAINT principal_login_valid
        CHECK (login_name ~ '^[a-zA-Z0-9][a-zA-Z0-9._@+-]{0,253}$');

ALTER TABLE resolve.asset_owner_teams
    ADD COLUMN IF NOT EXISTS team_name varchar(120);
