#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
mkdir -p .build
javac --release 21 -d .build \
    backend/src/main/java/io/muzoo/ssc/resolve/domain/*.java \
    backend/src/main/java/io/muzoo/ssc/resolve/ingest/TaskParser.java \
    backend/src/test/java/io/muzoo/ssc/resolve/domain/*.java
out=$(mktemp)
trap 'rm -f "$out"' EXIT HUP INT TERM
java -ea -cp .build io.muzoo.ssc.resolve.domain.Session02ContractTest "$out"
python3 scripts/check_session02_contracts.py
python3 - "$out" <<'PY'
import json
import sys
from pathlib import Path
from jsonschema import Draft202012Validator, FormatChecker

root = Path(__file__).resolve().parent
schema = json.loads((root / 'contracts/resolve-posture-v0.schema.json').read_text())
data = json.loads(Path(sys.argv[1]).read_text())
Draft202012Validator(schema, format_checker=FormatChecker()).validate(data)
assert data['sourceApp'] == 'Resolve'
assert data['completeness'] == 'PROVISIONAL_UNVERIFIED'
assert 'sourceFindingId' not in data and 'ticketId' not in data and 'sourceLogIds' not in data
print('Generated posture-metrics JSON schema: PASS (temporary file; fixtures unchanged)')
PY
