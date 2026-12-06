import json
from pathlib import Path
from jsonschema import Draft202012Validator, FormatChecker

schema = json.loads(Path('contracts/resolve-import-journal-v0.schema.json').read_text())
Draft202012Validator.check_schema(schema)
validator = Draft202012Validator(schema, format_checker=FormatChecker())
valid = json.loads(Path('contracts/fixtures/session-07/valid-import-result.json').read_text())
invalid = json.loads(Path('contracts/fixtures/session-07/invalid-import-result.json').read_text())
assert validator.is_valid(valid), list(validator.iter_errors(valid))
assert not validator.is_valid(invalid)
assert valid['status'] == 'PENDING_ASSET_REVIEW'
assert valid['stagedRecordCount'] == 2
assert valid['replayed'] is False
assert 'rawPayload' not in valid and 'sourceLogIds' not in valid
print('Session07 internal journal result: valid accepted, invalid rejected; 4 assertions PASS')
