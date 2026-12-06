import json
from pathlib import Path
from jsonschema import Draft202012Validator, FormatChecker

root = Path(__file__).resolve().parents[1]
fixtures = root / "contracts/fixtures/session-02"
checks = [
    ("contracts/resolve-provisional-sla-v0.schema.json", "*sla*.json"),
    ("contracts/resolve-posture-v0.schema.json", "*posture*.json"),
]
count = 0
for schema_file, pattern in checks:
    schema = json.loads((root / schema_file).read_text())
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    for path in sorted(fixtures.glob(pattern)):
        data = json.loads(path.read_text())
        errors = list(validator.iter_errors(data))
        expected_valid = path.name.startswith("valid-")
        assert (not errors) == expected_valid, (path.name, [error.message for error in errors])
        count += 1
        print(f"{'PASS' if expected_valid else 'REJECT'} {path.name}: {len(errors)} schema errors")
assert count == 7, f"Expected 7 fixtures, checked {count}"
print(f"Two Draft2020-12 schemas, {count} synthetic fixtures: PASS")
