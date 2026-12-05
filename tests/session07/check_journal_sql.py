from pathlib import Path
sql = Path('backend/src/main/resources/db/migration/V4__source_import_journal.sql').read_text()
repo = Path('backend/src/main/java/io/muzoo/ssc/patchit/repository/JdbcImportBatchRepository.java').read_text()
service = Path('backend/src/main/java/io/muzoo/ssc/patchit/service/TaskImportService.java').read_text()
checks = [
    ('parent source key', 'batch_full_source_reference_unique' in sql),
    ('payload table', 'CREATE TABLE patchit.source_import_payloads' in sql),
    ('candidate table', 'CREATE TABLE patchit.source_import_records' in sql),
    ('payload and issuer key', 'payload_source_unique UNIQUE (tenant_id, source_issuer, source_export_id)' in sql),
    ('composite tenant source FK', 'CONSTRAINT payload_source_fk FOREIGN KEY' in sql),
    ('candidate tenant FK', 'CONSTRAINT import_record_source_fk FOREIGN KEY' in sql),
    ('payload hash', "payload_sha256 ~ '^[0-9a-f]{64}$'" in sql),
    ('record hash', "record_sha256 ~ '^[0-9a-f]{64}$'" in sql),
    ('exact stored body', 'raw_payload text NOT NULL' in sql),
    ('payload size enforced', 'octet_length(raw_payload) BETWEEN 1 AND 1000000' in sql),
    ('immutable payload trigger', 'BEFORE UPDATE OR DELETE ON patchit.source_import_payloads' in sql),
    ('immutable candidates trigger', 'BEFORE UPDATE OR DELETE ON patchit.source_import_records' in sql),
    ('conflict-safe reserve', 'ON CONFLICT (tenant_id, source_issuer, source_export_id) DO NOTHING' in repo),
    ('source identity preserved', 'source_finding_id, asset_ref' in repo),
    ('transactional service', '@Transactional' in service),
    ('nonfinal Spring service proxy', 'public class TaskImportService' in service and 'public final class TaskImportService' not in service),
    ('default disabled', 'patchit.import.internal-enabled:false' in service),
    ('persisted candidate replay check', 'persisted_count' in repo and 'persistedRecordCount()' in service),
    ('no ticket writes', 'INSERT INTO patchit.tickets' not in repo and 'INSERT INTO patchit.tickets' not in service),
]
for name, matched in checks:
    assert matched, name
print(f'Session07 SQL/Java static contract markers: {len(checks)} PASS (NOT DB execution)')
