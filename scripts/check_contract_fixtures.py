import json
from pathlib import Path
from jsonschema import Draft202012Validator

root = Path(__file__).resolve().parents[1]
schema = json.loads((root / "contracts/patchit-provisional-judgeit-v0.schema.json").read_text())
Draft202012Validator.check_schema(schema)
validator = Draft202012Validator(schema)
fixtures = sorted((root / "contracts/fixtures").glob("*.json"))
assert len(fixtures) == 4
for path in fixtures:
    data = json.loads(path.read_text())
    errors = list(validator.iter_errors(data))
    should_pass = path.name.startswith("valid-")
    assert (len(errors) == 0) == should_pass, (path.name, [error.message for error in errors])
    print(f"{'PASS' if should_pass else 'REJECT'} {path.name} errors={len(errors)}")
print("schema validated: 1 positive and 3 negative synthetic fixtures")
