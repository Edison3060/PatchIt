DO $guard$
BEGIN
    IF current_database() !~ '^patchit_test_[A-Za-z0-9_]+$' THEN
        RAISE EXCEPTION 'Only disposable patchit_test_* database allowed';
    END IF;
END;
$guard$;

BEGIN;

INSERT INTO patchit.tenants (tenant_id, tenant_key)
VALUES
    ('22222222-2222-4222-8222-222222222222', 'patchit_test_tenant_a'),
    ('88888888-8888-4888-8888-888888888888', 'patchit_test_tenant_b');

INSERT INTO patchit.principals (principal_id, login_name, password_hash)
VALUES
    ('11111111-1111-4111-8111-111111111111', 'test_owner_a', '$2b$12$' || repeat('A', 53)),
    ('99999999-9999-4999-8999-999999999999', 'test_owner_b', '$2b$12$' || repeat('B', 53));

INSERT INTO patchit.memberships (tenant_id, principal_id, role, active)
VALUES
    ('22222222-2222-4222-8222-222222222222', '11111111-1111-4111-8111-111111111111', 'ASSET_OWNER', true),
    ('88888888-8888-4888-8888-888888888888', '99999999-9999-4999-8999-999999999999', 'ASSET_OWNER', true);

INSERT INTO patchit.assets (tenant_id, asset_id, owner_principal_id, display_label)
VALUES
    ('22222222-2222-4222-8222-222222222222', '33333333-3333-4333-8333-333333333333', '11111111-1111-4111-8111-111111111111', 'Synthetic A'),
    ('88888888-8888-4888-8888-888888888888', '77777777-7777-4777-8777-777777777777', '99999999-9999-4999-8999-999999999999', 'Synthetic B');

INSERT INTO patchit.import_batches (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version)
VALUES
    ('22222222-2222-4222-8222-222222222222', '44444444-4444-4444-8444-444444444444', 'test-issuer', 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', 'local-test/0'),
    ('88888888-8888-4888-8888-888888888888', '66666666-6666-4666-8666-666666666666', 'test-issuer', 'cccccccc-cccc-4ccc-8ccc-cccccccccccc', 'local-test/0');

INSERT INTO patchit.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id)
VALUES
    ('22222222-2222-4222-8222-222222222222', '55555555-5555-4555-8555-555555555555', '33333333-3333-4333-8333-333333333333', '44444444-4444-4444-8444-444444444444', 'test-issuer', 'dddddddd-dddd-4ddd-8ddd-dddddddddddd'),
    ('88888888-8888-4888-8888-888888888888', 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa', '77777777-7777-4777-8777-777777777777', '66666666-6666-4666-8666-666666666666', 'test-issuer', 'eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee');

DO $assert$
DECLARE
    affected integer;
BEGIN
    SELECT count(*) INTO affected FROM patchit.assets
    WHERE tenant_id = '22222222-2222-4222-8222-222222222222'
      AND asset_id = '77777777-7777-4777-8777-777777777777';
    IF affected <> 0 THEN RAISE EXCEPTION 'Cross-tenant asset IDOR read'; END IF;

    SELECT count(*) INTO affected FROM patchit.tickets
    WHERE tenant_id = '22222222-2222-4222-8222-222222222222'
      AND ticket_id = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa';
    IF affected <> 0 THEN RAISE EXCEPTION 'Cross-tenant ticket IDOR read'; END IF;

    UPDATE patchit.assets SET display_label = 'SPOOFED'
    WHERE tenant_id = '22222222-2222-4222-8222-222222222222'
      AND asset_id = '77777777-7777-4777-8777-777777777777'
      AND owner_principal_id = '11111111-1111-4111-8111-111111111111';
    GET DIAGNOSTICS affected = ROW_COUNT;
    IF affected <> 0 THEN RAISE EXCEPTION 'Cross-tenant asset IDOR edit'; END IF;

    UPDATE patchit.tickets t SET state = 'IN_PROGRESS'
    WHERE t.tenant_id = '22222222-2222-4222-8222-222222222222'
      AND t.ticket_id = 'aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa'
      AND EXISTS (SELECT 1 FROM patchit.assets a
          WHERE a.tenant_id = t.tenant_id AND a.asset_id = t.asset_id
            AND a.owner_principal_id = '11111111-1111-4111-8111-111111111111');
    GET DIAGNOSTICS affected = ROW_COUNT;
    IF affected <> 0 THEN RAISE EXCEPTION 'Cross-tenant ticket IDOR edit'; END IF;

    UPDATE patchit.assets SET display_label = 'WRONG OWNER'
    WHERE tenant_id = '22222222-2222-4222-8222-222222222222'
      AND asset_id = '33333333-3333-4333-8333-333333333333'
      AND owner_principal_id = '99999999-9999-4999-8999-999999999999';
    GET DIAGNOSTICS affected = ROW_COUNT;
    IF affected <> 0 THEN RAISE EXCEPTION 'Wrong owner allowed mutation'; END IF;

    SELECT count(*) INTO affected FROM patchit.assets
    WHERE (tenant_id = '88888888-8888-4888-8888-888888888888'
           AND display_label = 'Synthetic B')
       OR (tenant_id = '22222222-2222-4222-8222-222222222222'
           AND display_label = 'Synthetic A');
    IF affected <> 2 THEN RAISE EXCEPTION 'Unauthorized state mutated'; END IF;
END;
$assert$;

ROLLBACK;
