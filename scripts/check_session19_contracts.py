import json
from pathlib import Path

from jsonschema import Draft202012Validator, FormatChecker
from referencing import Registry, Resource

ROOT = Path(__file__).resolve().parents[1]
POPULATION_ID = "https://resolve.invalid/contracts/posture-metrics.schema.json"


def read(path):
    return json.loads((ROOT / path).read_text(encoding="utf-8"))


population = read("contracts/posture-metrics.schema.json")
aggregation = read("contracts/posture-aggregation.schema.json")
registry = Registry().with_resource(POPULATION_ID, Resource.from_contents(population))

for name, schema in (("population", population), ("aggregation", aggregation)):
    Draft202012Validator.check_schema(schema)
    validator = Draft202012Validator(schema, registry=registry, format_checker=FormatChecker())
    for case, expected in (("valid", True), ("invalid", False)):
        fixture = read(f"fixtures/session19/{name}-{case}.json")
        actual = validator.is_valid(fixture)
        if actual != expected:
            raise SystemExit(f"{name}-{case}: expected {expected}, received {actual}")
        print(f"{name}-{case}: {'accepted' if actual else 'rejected'}")
