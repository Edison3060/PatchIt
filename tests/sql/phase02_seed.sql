DO $guard$
BEGIN
    IF left(current_database(), 13) <> 'resolve_test_' THEN
        RAISE EXCEPTION 'requires dedicated disposable resolve_test_ database';
    END IF;
END;
$guard$;

BEGIN;
INSERT INTO resolve.tenants (tenant_id, tenant_key) VALUES
('11111111-1111-4111-8111-111111111111', 'synthetic-a'),
('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'synthetic-b');
INSERT INTO resolve.assets (tenant_id, asset_id, owner_principal_id, display_label) VALUES
('11111111-1111-4111-8111-111111111111', '22222222-2222-4222-8222-222222222222', '33333333-3333-4333-8333-333333333333', 'synthetic-a-asset'),
('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc', 'synthetic-b-asset');
INSERT INTO resolve.import_batches (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version) VALUES
('11111111-1111-4111-8111-111111111111', '55555555-5555-4555-8555-555555555555', 'rescore-provisional', '66666666-6666-4666-8666-666666666666', 'resolve-provisional/0'),
('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', 'rescore-provisional', '66666666-6666-4666-8666-666666666666', 'resolve-provisional/0');
INSERT INTO resolve.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id) VALUES
('11111111-1111-4111-8111-111111111111', '44444444-4444-4444-8444-444444444444', '22222222-2222-4222-8222-222222222222', '55555555-5555-4555-8555-555555555555', 'rescore-provisional', '77777777-7777-4777-8777-777777777777'),
('aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', 'eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', 'rescore-provisional', '77777777-7777-4777-8777-777777777777');
COMMIT;
