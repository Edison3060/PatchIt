ALTER TABLE patchit.source_import_records
    ADD COLUMN source_policy_version varchar(80),
    ADD COLUMN source_event_at timestamptz,
    ADD CONSTRAINT source_sla_metadata_paired CHECK (
        (source_policy_version IS NULL AND source_event_at IS NULL)
        OR (source_policy_version IS NOT NULL AND source_event_at IS NOT NULL
            AND source_policy_version ~ '^[A-Za-z0-9._/-]{1,80}$')
    );
