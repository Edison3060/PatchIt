import json
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker


ROOT = Path(__file__).resolve().parents[1] / "contracts"

for name, schema_name, invalid_fields in [
    ("escalation", "escalation-policy", {"routeKey", "retrySeconds", "maxAttempts"}),
    ("history", "history", {"asOf", "breachCount", "events"}),
]:
    schema = json.loads((ROOT / f"patchit-sla-{schema_name}-v0.schema.json").read_text())
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    for fixture, expected in [("valid", set()), ("invalid", invalid_fields)]:
        payload = json.loads((ROOT / "fixtures" / "session-14" / f"{name}-{fixture}.json").read_text())
        errors = {error.path[0] for error in validator.iter_errors(payload)}
        assert errors == expected, (name, fixture, errors)
        print(f"{name}-{fixture}: {sorted(errors)}")
