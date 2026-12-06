DO $assert$
BEGIN
    IF left(current_database(), 13) <> 'resolve_test_' THEN
        RAISE EXCEPTION 'requires dedicated disposable resolve_test_ database';
    END IF;
    IF (SELECT count(*) FROM resolve.tenants WHERE tenant_key LIKE 'synthetic-%') <> 2 THEN
        RAISE EXCEPTION 'tenant seed lost';
    END IF;
    IF (SELECT count(*) FROM resolve.import_batches WHERE source_export_id = '66666666-6666-4666-8666-666666666666') <> 2 THEN
        RAISE EXCEPTION 'import batches lost or cross-tenant de-duplicated';
    END IF;
    IF (SELECT count(*) FROM resolve.tickets WHERE source_finding_id = '77777777-7777-4777-8777-777777777777') <> 2 THEN
        RAISE EXCEPTION 'tickets lost or cross-tenant de-duplicated';
    END IF;
    IF (SELECT count(*) FROM resolve.tickets WHERE ticket_id = source_finding_id) <> 0 THEN
        RAISE EXCEPTION 'source identity conflated with local ticket identity';
    END IF;
END;
$assert$;
