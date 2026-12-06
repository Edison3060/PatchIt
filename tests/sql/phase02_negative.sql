DO $guard$
BEGIN
    IF left(current_database(), 13) <> 'resolve_test_' THEN
        RAISE EXCEPTION 'requires dedicated disposable resolve_test_ database';
    END IF;
END;
$guard$;

BEGIN;
DO $test$
DECLARE
    expected_failures integer := 0;
BEGIN
    BEGIN
        INSERT INTO resolve.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id) VALUES
        ('11111111-1111-4111-8111-111111111111', '88888888-8888-4888-8888-888888888888', '22222222-2222-4222-8222-222222222222', '55555555-5555-4555-8555-555555555555', 'rescore-provisional', '77777777-7777-4777-8777-777777777777');
        RAISE EXCEPTION 'duplicate finding was accepted';
    EXCEPTION WHEN unique_violation THEN
        expected_failures := expected_failures + 1;
    END;
    BEGIN
        INSERT INTO resolve.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id) VALUES
        ('11111111-1111-4111-8111-111111111111', '88888888-8888-4888-8888-888888888888', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', '55555555-5555-4555-8555-555555555555', 'rescore-provisional', '99999999-9999-4999-8999-999999999999');
        RAISE EXCEPTION 'cross-tenant asset was accepted';
    EXCEPTION WHEN foreign_key_violation THEN
        expected_failures := expected_failures + 1;
    END;
    BEGIN
        INSERT INTO resolve.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id) VALUES
        ('11111111-1111-4111-8111-111111111111', '88888888-8888-4888-8888-888888888888', '22222222-2222-4222-8222-222222222222', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', 'rescore-provisional', '99999999-9999-4999-8999-999999999999');
        RAISE EXCEPTION 'cross-tenant import batch was accepted';
    EXCEPTION WHEN foreign_key_violation THEN
        expected_failures := expected_failures + 1;
    END;
    BEGIN
        INSERT INTO resolve.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id) VALUES
        ('11111111-1111-4111-8111-111111111111', '88888888-8888-4888-8888-888888888888', '22222222-2222-4222-8222-222222222222', '55555555-5555-4555-8555-555555555555', 'another-issuer', '99999999-9999-4999-8999-999999999999');
        RAISE EXCEPTION 'mismatched source issuer was accepted';
    EXCEPTION WHEN foreign_key_violation THEN
        expected_failures := expected_failures + 1;
    END;
    BEGIN
        UPDATE resolve.tickets SET source_finding_id = '99999999-9999-4999-8999-999999999999' WHERE tenant_id = '11111111-1111-4111-8111-111111111111' AND ticket_id = '44444444-4444-4444-8444-444444444444';
        RAISE EXCEPTION 'source finding rewrite was accepted';
    EXCEPTION WHEN check_violation THEN
        expected_failures := expected_failures + 1;
    END;
    BEGIN
        UPDATE resolve.import_batches SET source_export_id = '99999999-9999-4999-8999-999999999999' WHERE tenant_id = '11111111-1111-4111-8111-111111111111' AND import_batch_id = '55555555-5555-4555-8555-555555555555';
        RAISE EXCEPTION 'source export rewrite was accepted';
    EXCEPTION WHEN check_violation THEN
        expected_failures := expected_failures + 1;
    END;
    BEGIN
        INSERT INTO resolve.assets (tenant_id, asset_id, owner_principal_id, display_label) VALUES
        ('11111111-1111-4111-8111-111111111111', '99999999-9999-4999-8999-999999999999', NULL, 'no-owner');
        RAISE EXCEPTION 'missing owner was accepted';
    EXCEPTION WHEN not_null_violation THEN
        expected_failures := expected_failures + 1;
    END;
    IF expected_failures <> 7 THEN
        RAISE EXCEPTION 'expected exactly 7 negative rejections';
    END IF;
END;
$test$;
ROLLBACK;
