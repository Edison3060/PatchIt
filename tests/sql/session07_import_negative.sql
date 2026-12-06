BEGIN;

DO $guard$
DECLARE
    t uuid := 'eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee';
    batch uuid := 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb';
    export_id uuid := 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
    before_count integer;
    after_count integer;
BEGIN
    INSERT INTO resolve.tenants (tenant_id, tenant_key)
    VALUES (t, 'resolve_test_session07_negative');
    SELECT count(*) INTO before_count FROM resolve.import_batches WHERE tenant_id = t;
    BEGIN
        INSERT INTO resolve.import_batches
            (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version)
        VALUES (t, batch, 'rescore.provisional', export_id, 'resolve-rescore/0');
        INSERT INTO resolve.source_import_payloads
            (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version,
             payload_sha256, raw_payload, record_count, status)
        VALUES (t, batch, 'rescore.provisional', export_id, 'resolve-rescore/0',
                repeat('a', 64), '{}', 1, 'PENDING_ASSET_REVIEW');
        INSERT INTO resolve.source_import_records
            (tenant_id, import_batch_id, source_issuer, source_finding_id, asset_ref,
             source_log_ids, record_sha256, cvss_vector, cvss_score, severity)
        VALUES (t, batch, 'rescore.provisional', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc',
                'CMDB:asset-01', '[]'::jsonb, repeat('b',64),
                'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H', 99, 'CRITICAL');
        RAISE EXCEPTION 'Expected check violation for oversized score';
    EXCEPTION WHEN check_violation THEN
        NULL;
    END;
    SELECT count(*) INTO after_count FROM resolve.import_batches WHERE tenant_id = t;
    IF after_count <> before_count THEN
        RAISE EXCEPTION 'Atomic rollback left a batch row';
    END IF;
    IF EXISTS (SELECT 1 FROM resolve.source_import_payloads WHERE tenant_id = t)
       OR EXISTS (SELECT 1 FROM resolve.source_import_records WHERE tenant_id = t) THEN
        RAISE EXCEPTION 'Atomic rollback left source records';
    END IF;
    INSERT INTO resolve.import_batches
        (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version)
    VALUES (t, batch, 'rescore.provisional', export_id, 'resolve-rescore/0');
    BEGIN
        INSERT INTO resolve.source_import_payloads
            (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version,
             payload_sha256, raw_payload, record_count, status)
        VALUES (t, batch, 'rescore.provisional', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd',
                'resolve-rescore/0', repeat('a',64), '{}', 1, 'PENDING_ASSET_REVIEW');
        RAISE EXCEPTION 'Expected full issuer/export/version FK rejection';
    EXCEPTION WHEN foreign_key_violation THEN
        NULL;
    END;
    INSERT INTO resolve.source_import_payloads
        (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version,
         payload_sha256, raw_payload, record_count, status)
    VALUES (t, batch, 'rescore.provisional', export_id,
            'resolve-rescore/0', repeat('a',64), '{}', 1, 'PENDING_ASSET_REVIEW');
    BEGIN
        UPDATE resolve.source_import_payloads SET raw_payload = '{"changed":true}'
        WHERE tenant_id = t AND import_batch_id = batch;
        RAISE EXCEPTION 'Expected append-only trigger rejection';
    EXCEPTION WHEN check_violation THEN
        NULL;
    END;
    IF (SELECT raw_payload FROM resolve.source_import_payloads
        WHERE tenant_id = t AND import_batch_id = batch) <> '{}' THEN
        RAISE EXCEPTION 'Immutable source payload altered';
    END IF;
END;
$guard$;

ROLLBACK;
