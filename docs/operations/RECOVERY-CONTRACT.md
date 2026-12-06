# Disposable recovery rehearsal contract

The rehearsal takes a whole synthetic Resolve database and synthetic media files named by opaque evidence reference. Use a quiesced fixture and a fresh loopback target named resolve_test_session21_<suffix>. The PostgreSQL user is resolve_test. Pass a private PGPASSFILE if needed. The helper selects fixed loopback addressing and never uses a database URL.

The bundle contains database.dump, manifest.json and media/. The manifest uses version resolve-recovery-rehearsal/1 and carries UTC capture time, source database name, successful Flyway version/checksum pairs, a database content digest, the archive SHA-256, and a SHA-256 for each referenced evidence file. The digest covers ordered assets, import journal records and payloads, tickets, SLA history, retest requests, verifications and audit events. Only an isolated synthetic test fixture may use this helper.

Restore requires a separately trusted migration ledger and minimum acceptable UTC capture timestamp. It checks freshness, source/target separation, archive digest, exact evidence set and each file digest before restoring once with pg_restore --single-transaction. It confirms the same migration ledger, reference set and digest in the target. Keep any target that fails post-restore verification isolated for diagnosis and use a new empty target on retry. The helper has no database drop, data cleanup or cutover operation.

For the manual tabletop, quiesce the application, collect database and synthetic media into one protected bundle, and recover with writers stopped. Archive restoration recovers schema and data. Production role grants, encrypted remote backup custody, real media retention, incident procedures, recovery thresholds, and independent acceptance require approval before production use.

PostgreSQL 17 documents the consistent single-database archive and transactional restore behavior. Reviewed 2026-11-29. [pg_dump](https://www.postgresql.org/docs/17/app-pgdump.html) and [pg_restore](https://www.postgresql.org/docs/17/app-pgrestore.html).
