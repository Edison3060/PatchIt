#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
tmpdir="$(mktemp -d)"
trap 'rm -rf "$tmpdir"' EXIT HUP INT TERM
javac --release 21 -d "$tmpdir" backend/src/main/java/io/muzoo/ssc/patchit/web/dto/DomainDtoEnvelope.java backend/src/test/java/io/muzoo/ssc/patchit/web/dto/DomainDtoContractSmoke.java
java -cp "$tmpdir" io.muzoo.ssc.patchit.web.dto.DomainDtoContractSmoke
python3 scripts/check_session04_contracts.py
node --experimental-strip-types --test frontend/tests/health.test.mjs
