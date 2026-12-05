import json
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker

ROOT = Path(__file__).resolve().parents[1] / "contracts"
FIXTURES = ROOT / "fixtures" / "session-13"


def check(schema, fixtures):
    contract = json.loads((ROOT / schema).read_text())
    Draft202012Validator.check_schema(contract)
    validator = Draft202012Validator(contract, format_checker=FormatChecker())
    for name, expected in fixtures:
        actual = validator.is_valid(json.loads((FIXTURES / name).read_text()))
        if actual != expected:
            raise AssertionError(f"{name}: expected {expected}, got {actual}")
        print(f"{name}: {'accepted' if actual else 'rejected'}")


check("patchit-judgeit-sla-v1.schema.json", [
    ("import-sla-valid.json", True),
    ("import-sla-invalid.json", False),
])
check("patchit-sla-clock-policy-v0.schema.json", [
    ("clock-policy-valid.json", True),
    ("clock-policy-invalid.json", False),
])
