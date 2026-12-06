import json
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker

root = Path(__file__).resolve().parents[1]
contracts = root / "contracts"
fixtures = contracts / "fixtures" / "session-11"
cases = {
    "resolve-ticket-creation-v0.schema.json": (
        ("ticket-created.json", True),
        ("ticket-created-invalid.json", False),
    ),
    "resolve-ticket-transition-v0.schema.json": (
        ("transition-started.json", True),
        ("transition-claimed.json", True),
        ("transition-invalid.json", False),
    ),
}

for schema_name, examples in cases.items():
    schema = json.loads((contracts / schema_name).read_text())
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    for fixture_name, expected in examples:
        data = json.loads((fixtures / fixture_name).read_text())
        actual = validator.is_valid(data)
        if actual != expected:
            raise AssertionError(f"{fixture_name}: expected {expected}, observed {actual}")
        print(f"{fixture_name}: {'ACCEPT' if actual else 'REJECT'} as expected")
