from pathlib import Path
import json
from jsonschema import Draft202012Validator, FormatChecker

root = Path(__file__).resolve().parents[1]
schema = json.loads((root / 'contracts/resolve-foundation-row-v0.schema.json').read_text())
Draft202012Validator.check_schema(schema)
validator = Draft202012Validator(schema, format_checker=FormatChecker())
positive = json.loads((root / 'contracts/fixtures/session-03/valid-foundation-record.json').read_text())
negative = json.loads((root / 'contracts/fixtures/session-03/invalid-foundation-owner.json').read_text())
assert not list(validator.iter_errors(positive)), 'valid foundation fixture rejected'
assert list(validator.iter_errors(negative)), 'invalid owner accepted'
sql = (root / 'backend/src/main/resources/db/migration/V1__foundation.sql').read_text()
markers = [
    'CREATE SCHEMA IF NOT EXISTS resolve',
    'CREATE TABLE resolve.tenants',
    'CREATE TABLE resolve.assets',
    'CREATE TABLE resolve.import_batches',
    'CREATE TABLE resolve.tickets',
    'ticket_asset_fk FOREIGN KEY (tenant_id, asset_id)',
    'ticket_batch_fk FOREIGN KEY (tenant_id, import_batch_id, source_issuer)',
    'batch_issuer_reference_unique UNIQUE (tenant_id, import_batch_id, source_issuer)',
    'batch_source_unique UNIQUE (tenant_id, source_issuer, source_export_id)',
    'ticket_source_unique UNIQUE (tenant_id, asset_id, source_issuer, source_finding_id)',
    'CREATE TRIGGER ticket_identity_immutable',
    'CREATE TRIGGER import_batch_identity_immutable',
]
for marker in markers:
    assert marker in sql, f'missing migration guard: {marker}'
for forbidden in ['DROP TABLE', 'TRUNCATE ', 'DELETE FROM']:
    assert forbidden not in sql.upper(), f'destructive operation in V1: {forbidden}'
app = (root / 'backend/src/main/resources/application.yaml').read_text()
for token in ['default-schema: resolve', 'schemas: resolve', 'baseline-on-migrate: false', 'clean-disabled: true', 'validate-on-migrate: true']:
    assert token in app, f'missing flyway setting: {token}'
print('Phase02 migration STATIC PASS: 2 JSON schema fixture outcomes; 12 DDL markers; no destructive SQL; 5 Flyway flags')
