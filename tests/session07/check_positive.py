import json
from pathlib import Path
from jsonschema import Draft202012Validator, FormatChecker

schema = json.loads(Path('contracts/remediation-tasks.schema.json').read_text())
fixture = json.loads(Path('contracts/fixtures/session-07/valid-remediation.json').read_text())
Draft202012Validator.check_schema(schema)
Draft202012Validator(schema, format_checker=FormatChecker()).validate(fixture)
assert fixture['schemaVersion'] == 'resolve-rescore/0'
assert fixture['sourceApp'] == 'Rescore'
assert fixture['tenantId'] == '11111111-1111-4111-8111-111111111111'
assert len(fixture['tasks']) == 2
assert fixture['tasks'][0]['sourceFindingId'] == '33333333-3333-4333-8333-333333333333'
assert fixture['tasks'][0]['sourceLogIds'] == ['55555555-5555-4555-8555-555555555555']
assert fixture['tasks'][0]['cvssVector'].startswith('CVSS:3.1/')
assert fixture['tasks'][0]['dueAt'] == '2026-12-01T00:00:00Z'
assert fixture['tasks'][1]['dueAt'] is None
print('Session07 positive JSON Schema: valid fixture accepted, 9 field assertions PASS')
