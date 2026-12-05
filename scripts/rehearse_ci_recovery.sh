#!/bin/sh
set -eu
umask 077

temporary=$(mktemp -d)
trap 'rm -rf "$temporary"' EXIT
port=5432
source=patchit_test_session21_ci
target=patchit_test_session21_restoredci
helper=scripts/rehearse_recovery.py

for tool in psql pg_dump pg_restore; do
    "$tool" --version | grep -Eq '[(]PostgreSQL[)] 16[.]'
done

mkdir "$temporary/media"
printf '%s\n' 'synthetic CI fix' > "$temporary/media/ev_fix_21"
printf '%s\n' 'synthetic CI retest' > "$temporary/media/ev_retest_21"
threshold=$(date -u +%Y-%m-%dT%H:%M:%SZ)
python3 - "$temporary/ledger.json" <<'PY'
import sys
from argparse import Namespace
from pathlib import Path
sys.path.insert(0, "scripts")
from rehearse_recovery import LEDGER_SQL, psql

Path(sys.argv[1]).write_bytes(psql(Namespace(database="patchit_test_session21_ci", port=5432), LEDGER_SQL))
PY
python3 "$helper" capture --database "$source" --port "$port" --bundle "$temporary/bundle" --media "$temporary/media"
python3 scripts/test_recovery_rejections.py --database "$target" --port "$port" --bundle "$temporary/bundle" --expected-migrations "$temporary/ledger.json" --not-before "$threshold"
python3 "$helper" restore --database "$target" --port "$port" --bundle "$temporary/bundle" --expected-migrations "$temporary/ledger.json" --not-before "$threshold"
