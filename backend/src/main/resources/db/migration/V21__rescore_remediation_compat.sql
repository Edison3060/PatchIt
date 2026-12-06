ALTER TABLE resolve.source_import_records
    ALTER COLUMN cvss_vector TYPE varchar(256);

ALTER TABLE resolve.source_import_records
    DROP CONSTRAINT IF EXISTS import_record_asset_ref_valid;

ALTER TABLE resolve.source_import_records
    ADD CONSTRAINT import_record_asset_ref_valid
        CHECK (asset_ref ~ '^[A-Za-z0-9._:/-]{1,120}$');
