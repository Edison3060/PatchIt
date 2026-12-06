import json
from pathlib import Path
from jsonschema import Draft202012Validator, FormatChecker

root = Path(__file__).resolve().parents[1]
schema = json.loads((root / 'contracts/resolve-domain-dto-v0.schema.json').read_text())
validator = Draft202012Validator(schema, format_checker=FormatChecker())
fixtures = [('valid-domain.json', True), ('invalid-domain-no-owner.json', False), ('invalid-domain-state.json', False)]
for name, expected in fixtures:
    data = json.loads((root / 'contracts/fixtures/session-04' / name).read_text())
    actual = not bool(list(validator.iter_errors(data)))
    if actual != expected:
        raise AssertionError(f'{name}: expected {expected}, observed {actual}')
    print(f'{name}: {"ACCEPT" if actual else "REJECT"} as expected')
print('Session04 synthetic JSON contract fixtures PASS: 3')
