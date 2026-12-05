import json
import sys
from pathlib import Path

from jsonschema import Draft202012Validator

SCHEMA = Path(__file__).resolve().parents[1] / "contracts/patchit-private-release-evidence-0.schema.json"
MAX_RECORD_BYTES = 65_536


def unique_properties(pairs):
    properties = dict(pairs)
    if len(properties) != len(pairs):
        raise ValueError("duplicate property")
    return properties


def main(arguments):
    if len(arguments) != 1:
        print("RELEASE_RECORD_INVALID USAGE", file=sys.stderr)
        return 1
    try:
        with Path(arguments[0]).open("rb") as source:
            content = source.read(MAX_RECORD_BYTES + 1)
        if len(content) > MAX_RECORD_BYTES:
            raise ValueError("oversized record")
        record = json.loads(content.decode("utf-8"), object_pairs_hook=unique_properties)
        schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
        if not Draft202012Validator(schema).is_valid(record):
            raise ValueError("schema mismatch")
    except (OSError, ValueError, RecursionError):
        print("RELEASE_RECORD_INVALID INPUT_OR_SCHEMA", file=sys.stderr)
        return 1

    blockers = [gate for gate, evidence in sorted(record["gates"].items()) if evidence["status"] != "passed"]
    if record["candidateRevision"] is None:
        blockers.append("candidateRevision")
    if record["lastAccepted"] != record["lastAssessed"]:
        blockers.append("lastAccepted")
    if record["nextUnresolved"] is not None:
        blockers.append("nextUnresolved")

    outcome = "RELEASE_BLOCKED" if blockers else "RELEASE_RECORD_READY_FOR_REVIEW"
    print(json.dumps({"outcome": outcome, "lastAssessed": record["lastAssessed"],
                      "lastAccepted": record["lastAccepted"], "nextUnresolved": record["nextUnresolved"],
                      "blockers": blockers}))
    return 2 if blockers else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
