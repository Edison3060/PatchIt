# Session 21 recovery rehearsal

Use two isolated PostgreSQL instances bound to 127.0.0.1, each started with a newly initialized data directory. Create a fresh PatchIt test database ending in `_source` and an empty one ending in `_restored`. Database names must start with `patchit_test_session21_`. Provision only synthetic inputs and test credentials.

1. Use the source JDBC URL as PATCHIT_TEST_SESSION21_URL. Run Session21AuthorizationTest to migrate V1–V19 and create actual synthetic asset, ticket, JudgeIt journal, verification and audit records. Write synthetic files named `ev_fix_21` and `ev_retest_21` into a private media directory. Capture the installed Flyway version/checksum pairs with the query in the recovery script while the fixture is available and save them separately from the archive.
2. Record a UTC threshold before capture. Run `python3 scripts/rehearse_recovery.py capture --port "$source_port" --database "$source_db" --bundle "$bundle" --media "$media"`. Expect `CAPTURE_VERIFIED` and a bundle with private permissions.
3. Simulate loss of the source only within the disposable fixture. The executed drill used `pg_ctl -D "$source_test_data" -m immediate stop` and checked that the source port was unavailable. Leave the empty target running.
4. Run `python3 scripts/rehearse_recovery.py restore --port "$target_port" --database "$target_db" --bundle "$bundle" --expected-migrations "$ledger" --not-before "$threshold"`. Expect `RESTORE_VERIFIED`, with matching row digest, references, media checksums and Flyway ledger. Compare the paired files to the original synthetic bytes.
5. Point PATCHIT_TEST_SESSION21_RESTORED_URL at the target. Run Session21RestoreDatabaseTest and expect HTTP 200 with status UP, 19 successful versioned migrations, and the verified ticket still joined to its asset, source finding, SLA history, fix reference and retest reference.

The executed test used PostgreSQL 17.12, JDK 21.0.13.1, Spring Boot 4.1.2 and JUnit Console 6.0.3. The first post-restore HTTP assertion was overly strict about the whole health document. The application returned status UP and liveness/readiness groups. Parsing the status field corrected the assertion, and the full isolated drill passed on a new destination.

Keep a failed destination isolated. Rehearsal rollback is to discard access to the failed target and retry against a new empty disposable database. The restored archive and media in this exercise contain synthetic data. Real custody, authorization, retention and production recovery acceptance remain open.
