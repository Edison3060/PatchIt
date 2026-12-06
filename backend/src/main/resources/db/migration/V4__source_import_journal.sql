ALTER TABLE resolve.import_batches
    ADD CONSTRAINT batch_full_source_reference_unique
    UNIQUE (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version);

CREATE TABLE resolve.source_import_payloads (
    tenant_id uuid NOT NULL,
    import_batch_id uuid NOT NULL,
    source_issuer varchar(120) NOT NULL,
    source_export_id uuid NOT NULL,
    source_schema_version varchar(80) NOT NULL,
    payload_sha256 char(64) NOT NULL,
    raw_payload text NOT NULL,
    record_count integer NOT NULL,
    status varchar(32) NOT NULL,
    received_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, import_batch_id),
    CONSTRAINT payload_source_fk FOREIGN KEY
        (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version)
        REFERENCES resolve.import_batches
        (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version),
    CONSTRAINT payload_source_unique UNIQUE (tenant_id, source_issuer, source_export_id),
    CONSTRAINT payload_batch_issuer_unique UNIQUE (tenant_id, import_batch_id, source_issuer),
    CONSTRAINT payload_digest_format CHECK (payload_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT payload_size_valid CHECK (octet_length(raw_payload) BETWEEN 1 AND 1000000),
    CONSTRAINT payload_count_valid CHECK (record_count BETWEEN 1 AND 1000),
    CONSTRAINT payload_status_valid CHECK (status = 'PENDING_ASSET_REVIEW')
);

CREATE TABLE resolve.source_import_records (
    tenant_id uuid NOT NULL,
    import_batch_id uuid NOT NULL,
    source_issuer varchar(120) NOT NULL,
    source_finding_id uuid NOT NULL,
    asset_ref varchar(120) NOT NULL,
    source_log_ids jsonb NOT NULL,
    record_sha256 char(64) NOT NULL,
    cvss_vector varchar(160) NOT NULL,
    cvss_score numeric NOT NULL,
    severity varchar(12) NOT NULL,
    due_at timestamptz,
    received_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (tenant_id, import_batch_id, source_finding_id, asset_ref),
    CONSTRAINT import_record_source_fk FOREIGN KEY (tenant_id, import_batch_id, source_issuer)
        REFERENCES resolve.source_import_payloads (tenant_id, import_batch_id, source_issuer),
    CONSTRAINT import_record_asset_ref_valid CHECK
        (asset_ref ~ '^[A-Za-z0-9._:-]{1,120}$'),
    CONSTRAINT import_record_log_array CHECK (jsonb_typeof(source_log_ids) = 'array'),
    CONSTRAINT import_record_digest_valid CHECK (record_sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT import_record_score_valid CHECK (cvss_score >= 0 AND cvss_score <= 10),
    CONSTRAINT import_record_severity_valid CHECK (severity IN ('CRITICAL','HIGH','MEDIUM','LOW','INFO'))
);

CREATE INDEX import_records_by_tenant_source_idx
    ON resolve.source_import_records (tenant_id, source_issuer, source_finding_id);

CREATE FUNCTION resolve.reject_import_journal_rewrite() RETURNS trigger LANGUAGE plpgsql AS $import_guard$
BEGIN
    RAISE EXCEPTION 'source import journal is append only' USING ERRCODE = '23514';
END;
$import_guard$;

CREATE TRIGGER source_import_payloads_immutable
BEFORE UPDATE OR DELETE ON resolve.source_import_payloads
FOR EACH ROW EXECUTE FUNCTION resolve.reject_import_journal_rewrite();

CREATE TRIGGER source_import_records_immutable
BEFORE UPDATE OR DELETE ON resolve.source_import_records
FOR EACH ROW EXECUTE FUNCTION resolve.reject_import_journal_rewrite();
