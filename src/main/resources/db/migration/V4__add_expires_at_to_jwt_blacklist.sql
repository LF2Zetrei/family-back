DELETE FROM jwt_blacklist;

ALTER TABLE jwt_blacklist
    ADD COLUMN expiry_date TIMESTAMPTZ NOT NULL;