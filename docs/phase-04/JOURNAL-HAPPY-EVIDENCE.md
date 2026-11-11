# Session07 JR-069: replay/idempotence happy evidence

Original happy acceptance requires PostgreSQL: twice importing identical producer-generated source file yields one set of imported records and stable audit. No real signed JudgeIt export, PostgreSQL16, Flyway or Spring HTTP/runtime available, so this evidence is deliberately **synthetic only**.

Run from repository root:
- sh scripts/test_session07_service.sh: OpenJDK21.0.12.1 compiles exact real TaskParser/ImportBatchRepository/JdbcImportBatchRepository/TaskImportService sources against minimal fake Spring and JdbcTemplate signatures, executes ImportServiceSmoke. Observed 28 synthetic assertions PASS exit0. Included checks: disabled-by-default rejects before write, fresh two-candidate staging returns expected result, exact second import returns same importBatchId, no second payload/candidate writes, separate export gets independent batch, expected source fields and status.
- python3 tests/session07/check_journal_sql.py: 17 V4/Java static markers PASS exit0; **not** PostgreSQL migration, FK/trigger enforcement or SQL parser.
- python3 tests/session07/check_journal_contract.py: strict result schema accepts positive fixture, rejects incorrect status/count/types; four assertions PASS exit0.
- sh scripts/test_session07_parser.sh: 34 JDK21 parser assertions PASS exit0; Python import schema fixture positive 9 and negative 13 outcomes pass when invoked separately.

The fake store simulates uniqueness and source storage only. No @Transactional runtime proxy, SQL lock, persistent audit counts, browser or no-mutation evidence exists. A V4 source journal is immutable candidate staging (PENDING_ASSET_REVIEW), **not ticket creation**; real acceptance will require a disposable DB + source producer signature/role review and verification of applied V2 history. V1–V3 unchanged. INT-007 remains PROVISIONAL, DEC-03 unsigned. Next JR-070 tests injected failure and guarded rollback fixture. Rollback only unmerged testing evidence.
