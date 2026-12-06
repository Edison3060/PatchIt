#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT HUP INT TERM
javac --release 21 -d "$tmpdir" backend/src/main/java/io/muzoo/ssc/resolve/RequiredConfiguration.java backend/src/test/java/io/muzoo/ssc/resolve/RequiredConfigurationSmoke.java
java -cp "$tmpdir" io.muzoo.ssc.resolve.RequiredConfigurationSmoke
python3 scripts/check_phase02_contracts.py
python3 scripts/check_phase02_migration_contract.py
python3 scripts/check_phase02_pg_fixtures.py
