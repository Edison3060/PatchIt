import json
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker


root = Path(__file__).resolve().parents[1]


def check(name, expected_invalid):
    schema = json.loads((root / f"contracts/resolve-{name}-v0.schema.json").read_text())
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, format_checker=FormatChecker())
    for variant, expected in (("valid", set()), ("invalid", expected_invalid)):
        fixture = json.loads((root / f"fixtures/session15/{name}-{variant}.json").read_text())
        actual = {tuple(error.absolute_path) for error in validator.iter_errors(fixture)}
        assert actual == expected, (name, variant, expected, actual)
        print(f"{name} {variant}: {len(actual)} expected errors")


check("retest-request", {("expectedRevision",), ("evidenceRef",)})
check("independent-verification", {("method",), ("observedAt",), ("policyVersion",)})
